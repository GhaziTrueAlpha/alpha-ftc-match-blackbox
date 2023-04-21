package org.firstinspires.ftc.teamcode.blackbox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PostMatchAnalyzer {
    public static final double BROWNOUT_VOLTS = 10.0;
    public static final double LOOP_BUDGET_MS = 24.0;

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
            if (findings.isEmpty()) out.append("No brownout or loop-overrun signatures found.\n");
            return out.toString();
        }
    }

    public Report analyze(List<TelemetrySample> input) {
        List<TelemetrySample> rows = usableRows(input);
        if (rows.isEmpty()) return new Report(0, 0.0, 0.0, 0.0, 0, new ArrayList<Finding>());
        double minVoltage = Double.MAX_VALUE;
        double sumVoltage = 0.0;
        double maxLoopMs = 0.0;
        int overruns = 0;
        for (TelemetrySample sample : rows) {
            minVoltage = Math.min(minVoltage, sample.voltage);
            sumVoltage += sample.voltage;
            maxLoopMs = Math.max(maxLoopMs, sample.loopMs);
            if (sample.loopMs > LOOP_BUDGET_MS) overruns++;
        }
        List<Finding> findings = new ArrayList<>();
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
                findings.add(new Finding("BROWNOUT_DIP", "warning", dipStart, dipEnd, dipDetail(dipMin)));
                inDip = false;
                dipMin = Double.MAX_VALUE;
            }
        }
        if (inDip) findings.add(new Finding("BROWNOUT_DIP", "warning", dipStart, dipEnd, dipDetail(dipMin)));
        return new Report(rows.size(), minVoltage, sumVoltage / rows.size(), maxLoopMs, overruns, findings);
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
