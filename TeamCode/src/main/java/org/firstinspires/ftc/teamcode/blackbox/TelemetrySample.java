package org.firstinspires.ftc.teamcode.blackbox;

import java.util.Locale;

public final class TelemetrySample {
    public final long timeMs;
    public final double voltage;
    public final double loopMs;
    public final String mode;
    public final double[] currents;
    public final double[] velocities;

    public TelemetrySample(long timeMs, double voltage, double loopMs, String mode, double[] currents, double[] velocities) {
        this.timeMs = Math.max(0L, timeMs);
        this.voltage = voltage;
        this.loopMs = loopMs;
        this.mode = mode == null ? "" : mode;
        this.currents = currents == null ? new double[0] : currents.clone();
        this.velocities = velocities == null ? new double[0] : velocities.clone();
    }

    public boolean hasFiniteCore() {
        return Double.isFinite(voltage) && voltage >= 0.0 && Double.isFinite(loopMs) && loopMs >= 0.0;
    }

    public static String csvHeader(int motorCount) {
        StringBuilder out = new StringBuilder("time_ms,voltage,loop_ms,mode");
        for (int i = 0; i < motorCount; i++) {
            out.append(",current_").append(i).append(",velocity_").append(i);
        }
        return out.toString();
    }

    public String toCsvRow(int motorCount) {
        StringBuilder out = new StringBuilder();
        out.append(timeMs).append(',')
            .append(fmt(voltage)).append(',')
            .append(fmt(loopMs)).append(',')
            .append(CsvTelemetryRecorder.sanitizeCell(mode));
        for (int i = 0; i < motorCount; i++) {
            out.append(',').append(fmt(i < currents.length ? currents[i] : 0.0));
            out.append(',').append(fmt(i < velocities.length ? velocities[i] : 0.0));
        }
        return out.toString();
    }

    private static String fmt(double value) {
        if (!Double.isFinite(value)) return "0.0";
        return String.format(Locale.US, "%.4f", value);
    }
}
