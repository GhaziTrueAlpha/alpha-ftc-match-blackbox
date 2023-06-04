package org.firstinspires.ftc.teamcode.blackbox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PostMatchAnalyzer {
    public static final double BROWNOUT_VOLTS = 10.0;
    public static final double STALL_AMPS = 8.0;
    public static final double STALL_VELOCITY = 40.0;
    public static final double LOOP_BUDGET_MS = 24.0;
    public static final long MIN_STALL_MS = 250L;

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
        public final List<Finding> findings;

        Report(int samples, double minVoltage, double avgVoltage, double maxLoopMs, int overruns, List<Finding> findings) {
            this.samples = samples;
            this.minVoltage = minVoltage;
            this.avgVoltage = avgVoltage;
            this.maxLoopMs = maxLoopMs;
            this.overruns = overruns;
            this.findings = Collections.unmodifiableList(new ArrayList<>(findings));
        }

        public String toText() {
            StringBuilder out = new StringBuilder();
            out.append(String.format(Locale.US, "Match Black Box: %d valid samples\n", samples));
            out.append(String.format(Locale.US, "Voltage min %.2f V, avg %.2f V | loop max %.1f ms, overruns %d\n", minVoltage, avgVoltage, maxLoopMs, overruns));
            for (Finding finding : findings) {
                out.append(String.format(Locale.US, "[%s] %s %d-%d ms: %s\n", finding.severity, finding.code, finding.startMs, finding.endMs, finding.detail));
            }
            if (findings.isEmpty()) out.append("No brownout, stall or loop-overrun signatures found.\n");
            return out.toString();
        }
    }

    public Report analyze(List<TelemetrySample> input) {
        List<TelemetrySample> rows = usableRows(input);
        if (rows.isEmpty()) return new Report(0, 0.0, 0.0, 0.0, 0, new ArrayList<Finding>());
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
            if (sample.loopMs > LOOP_BUDGET_MS) {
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
            findings.add(new Finding("LOOP_OVERRUN", maxLoopMs > LOOP_BUDGET_MS * 2.0 ? "critical" : "warning", firstOverrunMs, lastOverrunMs,
                String.format(Locale.US, "%d loops exceeded %.1f ms; worst was %.1f ms", overruns, LOOP_BUDGET_MS, maxLoopMs)));
        }
        scanStalls(rows, findings);
        return new Report(rows.size(), minVoltage, sumVoltage / rows.size(), maxLoopMs, overruns, findings);
    }

    private static void scanBrownout(List<TelemetrySample> rows, List<Finding> findings) {
        boolean inDip = false;
        long dipStart = 0L;
        long dipEnd = 0L;
        double dipMin = Double.MAX_VALUE;
        for (TelemetrySample sample : rows) {
            if (sample.voltage <= BROWNOUT_VOLTS) {
                if (!inDip) {
                    inDip = true;
                    dipStart = sample.timeMs;
                    dipMin = sample.voltage;
                }
                dipEnd = sample.timeMs;
                dipMin = Math.min(dipMin, sample.voltage);
            } else if (inDip) {
                findings.add(new Finding("BROWNOUT_DIP", dipMin <= BROWNOUT_VOLTS * 0.95 ? "critical" : "warning", dipStart, dipEnd, dipDetail(dipMin)));
                inDip = false;
                dipMin = Double.MAX_VALUE;
            }
        }
        if (inDip) findings.add(new Finding("BROWNOUT_DIP", dipMin <= BROWNOUT_VOLTS * 0.95 ? "critical" : "warning", dipStart, dipEnd, dipDetail(dipMin)));
    }

    private static void scanStalls(List<TelemetrySample> rows, List<Finding> findings) {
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
                    && sample.currents[motor] >= STALL_AMPS && sample.velocities[motor] <= STALL_VELOCITY;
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
                    if (duration >= MIN_STALL_MS) {
                        findings.add(new Finding("MOTOR_STALL", peak >= STALL_AMPS * 1.5 ? "critical" : "warning", stallStart, stallEnd,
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

    private static String dipDetail(double minVolts) {
        return String.format(Locale.US, "voltage dipped to %.2f V (floor %.1f V)", minVolts, BROWNOUT_VOLTS);
    }
}
