package org.firstinspires.ftc.teamcode.blackbox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CsvTelemetryRecorder {
    private final int motorCount;
    private final int maxRows;
    private final List<TelemetrySample> samples = new ArrayList<>();
    private boolean truncated;

    public CsvTelemetryRecorder(int motorCount, int maxRows) {
        if (motorCount < 0 || motorCount > 16) throw new IllegalArgumentException("motorCount must be between 0 and 16");
        if (maxRows < 1) throw new IllegalArgumentException("maxRows must be positive");
        this.motorCount = motorCount;
        this.maxRows = maxRows;
    }

    public boolean addSample(TelemetrySample sample) {
        if (sample == null || !sample.hasFiniteCore()) return false;
        if (samples.size() >= maxRows) {
            truncated = true;
            return false;
        }
        samples.add(sample);
        return true;
    }

    public int rowCount() {
        return samples.size();
    }

    public boolean isTruncated() {
        return truncated;
    }

    public List<TelemetrySample> samples() {
        return Collections.unmodifiableList(new ArrayList<>(samples));
    }

    public void clear() {
        samples.clear();
        truncated = false;
    }

    public String toCsv() {
        StringBuilder out = new StringBuilder(TelemetrySample.csvHeader(motorCount)).append('\n');
        for (TelemetrySample sample : samples) {
            out.append(sample.toCsvRow(motorCount)).append('\n');
        }
        return out.toString();
    }

    public static String sanitizeCell(String raw) {
        String value = raw == null ? "" : raw.trim().replace('\r', ' ').replace('\n', ' ');
        StringBuilder cleaned = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            cleaned.append(c < 0x20 ? ' ' : c);
        }
        String out = cleaned.toString();
        if (out.indexOf(',') >= 0 || out.indexOf('"') >= 0) {
            out = "\"" + out.replace("\"", "\"\"") + "\"";
        }
        return out;
    }
}
