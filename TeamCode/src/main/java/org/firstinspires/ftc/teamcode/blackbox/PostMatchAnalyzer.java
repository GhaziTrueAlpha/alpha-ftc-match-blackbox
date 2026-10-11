package org.firstinspires.ftc.teamcode.blackbox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PostMatchAnalyzer {
    public static final double DEFAULT_BROWNOUT_VOLTS = 10.0;
    public static final double DEFAULT_STALL_AMPS = 8.0;
    public static final double DEFAULT_STALL_VELOCITY = 40.0;
    public static final double DEFAULT_LOOP_BUDGET_MS = 24.0;
    public static final long DEFAULT_MIN_STALL_MS = 250L;

    private final double brownoutVolts;
    private final double stallAmps;
    private final double stallVelocity;
    private final double loopBudgetMs;
    private final long minStallMs;

    public PostMatchAnalyzer() {
        this(DEFAULT_BROWNOUT_VOLTS, DEFAULT_STALL_AMPS, DEFAULT_STALL_VELOCITY, DEFAULT_LOOP_BUDGET_MS, DEFAULT_MIN_STALL_MS);
    }

    public PostMatchAnalyzer(double brownoutVolts, double stallAmps, double stallVelocity, double loopBudgetMs, long minStallMs) {
        if (!(brownoutVolts > 0.0) || !(stallAmps > 0.0) || !(stallVelocity >= 0.0) || !(loopBudgetMs > 0.0) || minStallMs <= 0L) {
            throw new IllegalArgumentException("analyzer thresholds must be positive");
        }
        this.brownoutVolts = brownoutVolts;
        this.stallAmps = stallAmps;
        this.stallVelocity = stallVelocity;
        this.loopBudgetMs = loopBudgetMs;
        this.minStallMs = minStallMs;
    }

    public static final class Finding {
        public final String code;
        public final String severity;
        public final long startMs;
        public final long endMs;
        public final String detail;

        Finding(String code, String severity, long startMs, long endMs, String detail) {
            this.code = code;
            this.severity = severity;
            this.startMs = startMs;
            this.endMs = endMs;
            this.detail = detail;
        }
    }

    public static final class Report {
        public final int samples;
        public final double minVoltage;
        public final double avgVoltage;
        public final double maxLoopMs;
        public final int overruns;
        public final int score;
        public final String grade;
        public final List<Finding> findings;
        public final List<String> advice;

        Report(int samples, double minVoltage, double avgVoltage, double maxLoopMs, int overruns, int score, String grade, List<Finding> findings, List<String> advice) {
            this.samples = samples;
            this.minVoltage = minVoltage;
            this.avgVoltage = avgVoltage;
            this.maxLoopMs = maxLoopMs;
            this.overruns = overruns;
            this.score = score;
            this.grade = grade;
            this.findings = Collections.unmodifiableList(new ArrayList<>(findings));
            this.advice = Collections.unmodifiableList(new ArrayList<>(advice));
        }

        public String toText() {
            StringBuilder out = new StringBuilder();
            out.append(String.format(Locale.US, "Match Black Box: %d samples, score %d/100 (grade %s)\n", samples, score, grade));
            out.append(String.format(Locale.US, "Voltage min %.2f V, avg %.2f V | loop max %.1f ms, overruns %d\n", minVoltage, avgVoltage, maxLoopMs, overruns));
            for (Finding finding : findings) {
                out.append(String.format(Locale.US, "[%s] %s %d-%d ms: %s\n", finding.severity, finding.code, finding.startMs, finding.endMs, finding.detail));
            }
            if (findings.isEmpty()) out.append("No brownout, stall or loop-overrun signatures found.\n");
            for (String tip : advice) out.append("- ").append(tip).append('\n');
            return out.toString();
        }
    }

    public Report analyze(List<TelemetrySample> input) {
        List<TelemetrySample> rows = usableRows(input);
        if (rows.isEmpty()) {
            List<String> emptyAdvice = new ArrayList<>();
            emptyAdvice.add("No valid TelemetrySample rows were recorded.");
            return new Report(0, 0.0, 0.0, 0.0, 0, 100, "N/A", new ArrayList<Finding>(), emptyAdvice);
        }
        double minVoltage = Double.MAX_VALUE;
        double maxVoltage = -Double.MAX_VALUE;
        double sumVoltage = 0.0;
        double maxLoopMs = 0.0;
        int overruns = 0;
        long firstOverrunMs = -1L;
        long lastOverrunMs = 0L;
        for (TelemetrySample sample : rows) {
            minVoltage = Math.min(minVoltage, sample.voltage);
            maxVoltage = Math.max(maxVoltage, sample.voltage);
            sumVoltage += sample.voltage;
            maxLoopMs = Math.max(maxLoopMs, sample.loopMs);
            if (sample.loopMs > loopBudgetMs) {
                overruns++;
                if (firstOverrunMs < 0L) firstOverrunMs = sample.timeMs;
                lastOverrunMs = sample.timeMs;
            }
        }
        List<Finding> findings = new ArrayList<>();
        scanBrownout(rows, findings);
        if (!hasCode(findings, "BROWNOUT_DIP")) {
            double sag = maxVoltage - minVoltage;
            if (sag >= 2.0) {
                findings.add(new Finding("VOLTAGE_SAG", "warning", rows.get(0).timeMs, rows.get(rows.size() - 1).timeMs,
                    String.format(Locale.US, "pack voltage fell %.2f V from %.2f V to %.2f V", sag, maxVoltage, minVoltage)));
            }
        }
        if (overruns > 0) {
            findings.add(new Finding("LOOP_OVERRUN", maxLoopMs > loopBudgetMs * 2.0 ? "critical" : "warning", firstOverrunMs, lastOverrunMs,
                String.format(Locale.US, "%d loops exceeded %.1f ms; worst was %.1f ms", overruns, loopBudgetMs, maxLoopMs)));
        }
        scanStalls(rows, findings);

        int penalty = Math.min(45, 30 * countCode(findings, "BROWNOUT_DIP")) + Math.min(30, 12 * countCode(findings, "MOTOR_STALL"));
        if (overruns > 0) penalty += 15;
        if (maxLoopMs > loopBudgetMs * 2.0) penalty += 10;
        if (hasCode(findings, "VOLTAGE_SAG")) penalty += 10;
        int score = Math.max(0, 100 - penalty);
        String grade = score >= 90 ? "A" : score >= 80 ? "B" : score >= 70 ? "C" : score >= 55 ? "D" : "F";

        List<String> advice = new ArrayList<>();
        if (hasCode(findings, "BROWNOUT_DIP")) addOnce(advice, "Swap or recharge the battery before the next match and inspect the main power connector.");
        if (hasCode(findings, "VOLTAGE_SAG")) addOnce(advice, "Voltage sag is high without a full dip; check battery internal resistance and limit high-current bursts.");
        if (hasCode(findings, "MOTOR_STALL")) addOnce(advice, "Free the stalled mechanism, then lower its current limit or add a power ramp.");
        if (overruns > 0) addOnce(advice, "Move bulk sensor reads and telemetry updates out of the control loop; cache values between samples.");
        if (advice.isEmpty()) addOnce(advice, "No brownout, stall or loop-overrun signatures were detected.");
        if (rows.size() < 5) addOnce(advice, "Recording is very short; collect at least a few seconds of match data for a reliable diagnosis.");
        return new Report(rows.size(), minVoltage, sumVoltage / rows.size(), maxLoopMs, overruns, score, grade, findings, advice);
    }

    private void scanBrownout(List<TelemetrySample> rows, List<Finding> findings) {
        boolean inDip = false;
        long dipStart = 0L;
        long dipEnd = 0L;
        double dipMin = Double.MAX_VALUE;
        for (TelemetrySample sample : rows) {
            if (sample.voltage <= brownoutVolts) {
                if (!inDip) {
                    inDip = true;
                    dipStart = sample.timeMs;
                    dipMin = sample.voltage;
                }
                dipEnd = sample.timeMs;
                dipMin = Math.min(dipMin, sample.voltage);
            } else if (inDip) {
                findings.add(new Finding("BROWNOUT_DIP", dipMin <= brownoutVolts * 0.95 ? "critical" : "warning", dipStart, dipEnd, dipDetail(dipMin)));
                inDip = false;
                dipMin = Double.MAX_VALUE;
            }
        }
        if (inDip) findings.add(new Finding("BROWNOUT_DIP", dipMin <= brownoutVolts * 0.95 ? "critical" : "warning", dipStart, dipEnd, dipDetail(dipMin)));
    }

    private void scanStalls(List<TelemetrySample> rows, List<Finding> findings) {
        int motorCount = 0;
        for (TelemetrySample sample : rows) motorCount = Math.max(motorCount, sample.currents.length);
        for (int motor = 0; motor < motorCount; motor++) {
            boolean inStall = false;
            long stallStart = 0L;
            long stallEnd = 0L;
            double peak = 0.0;
            double endVelocity = 0.0;
            for (int i = 0; i <= rows.size(); i++) {
                TelemetrySample sample = i < rows.size() ? rows.get(i) : null;
                boolean stalled = sample != null && motor < sample.currents.length && motor < sample.velocities.length
                    && Double.isFinite(sample.currents[motor]) && Double.isFinite(sample.velocities[motor])
                    && sample.currents[motor] >= stallAmps && sample.velocities[motor] <= stallVelocity;
                if (stalled) {
                    if (!inStall) {
                        inStall = true;
                        stallStart = sample.timeMs;
                        peak = sample.currents[motor];
                    }
                    stallEnd = sample.timeMs;
                    peak = Math.max(peak, sample.currents[motor]);
                    endVelocity = sample.velocities[motor];
                } else if (inStall) {
                    long duration = stallEnd - stallStart;
                    if (duration >= minStallMs) {
                        findings.add(new Finding("MOTOR_STALL", peak >= stallAmps * 1.5 ? "critical" : "warning", stallStart, stallEnd,
                            String.format(Locale.US, "motor %d held at %.0f ticks/s while drawing %.1f A peak for %d ms", motor, endVelocity, peak, duration)));
                    }
                    inStall = false;
                }
            }
        }
    }

    private static boolean hasCode(List<Finding> findings, String code) {
        for (Finding finding : findings) if (finding.code.equals(code)) return true;
        return false;
    }

    private static int countCode(List<Finding> findings, String code) {
        int count = 0;
        for (Finding finding : findings) if (finding.code.equals(code)) count++;
        return count;
    }

    private static void addOnce(List<String> advice, String line) {
        if (!advice.contains(line)) advice.add(line);
    }

    private static List<TelemetrySample> usableRows(List<TelemetrySample> input) {
        List<TelemetrySample> rows = new ArrayList<>();
        if (input != null) {
            for (TelemetrySample sample : input) {
                if (sample != null && sample.hasFiniteCore()) rows.add(sample);
            }
        }
        Collections.sort(rows, new Comparator<TelemetrySample>() {
            @Override
            public int compare(TelemetrySample a, TelemetrySample b) {
                return Long.compare(a.timeMs, b.timeMs);
            }
        });
        return rows;
    }

    private String dipDetail(double minVolts) {
        return String.format(Locale.US, "voltage dipped to %.2f V (floor %.1f V)", minVolts, brownoutVolts);
    }
}
