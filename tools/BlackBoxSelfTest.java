import org.firstinspires.ftc.teamcode.blackbox.CsvTelemetryRecorder;
import org.firstinspires.ftc.teamcode.blackbox.PostMatchAnalyzer;
import org.firstinspires.ftc.teamcode.blackbox.TelemetrySample;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class BlackBoxSelfTest {
    private static int checks = 0;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static TelemetrySample row(long t, double volts, double loop, double[] amps, double[] ticks) {
        return new TelemetrySample(t, volts, loop, "teleop", amps, ticks);
    }

    private static double[] a(double... values) {
        return values;
    }

    private static boolean hasCode(PostMatchAnalyzer.Report report, String code) {
        for (PostMatchAnalyzer.Finding finding : report.findings) if (finding.code.equals(code)) return true;
        return false;
    }

    private static void testSamplesAndRecorder() throws Exception {
        TelemetrySample sample = row(50, 12.34, 6.25, a(1.5), a(220.0));
        check(sample.hasFiniteCore(), "finite sample accepted");
        check(!row(50, Double.NaN, 6.0, a(0), a(0)).hasFiniteCore(), "NaN voltage rejected");
        check(!row(50, 12.0, -1.0, a(0), a(0)).hasFiniteCore(), "negative loop time rejected");

        CsvTelemetryRecorder recorder = new CsvTelemetryRecorder(1, 2);
        check(recorder.addSample(sample), "first row accepted");
        check(recorder.addSample(row(100, 12.30, 600.0, a(2.0), a(210.0))), "second row accepted");
        check(!recorder.addSample(row(150, 12.20, 6.0, a(0), a(0))), "cap enforced");
        check(recorder.rowCount() == 2 && recorder.isTruncated(), "truncation flag set");
        check(!recorder.addSample(row(0, Double.NaN, 1.0, a(0), a(0))), "nonfinite row skipped");
        String csv = recorder.toCsv();
        check(csv.startsWith("time_ms,voltage,loop_ms,mode,current_0,velocity_0\n"), "header matches motor count");
        check(csv.contains("50,12.3400,6.2500,teleop,1.5000,220.0000\n"), "row formatted");
        check(CsvTelemetryRecorder.sanitizeCell("=SUM(A1,B1)").equals("\"'=SUM(A1,B1)\""), "formula and comma escaped");
        check(CsvTelemetryRecorder.sanitizeCell("line1\nline2").equals("line1 line2"), "newlines flattened");
        check(CsvTelemetryRecorder.sanitizeCell("say \"hi\"").equals("\"say \"\"hi\"\"\""), "quotes doubled");

        Path dir = Files.createTempDirectory("blackbox-selftest-");
        try {
            Path target = dir.resolve("nested/match.csv");
            recorder.writeTo(target);
            check(new String(Files.readAllBytes(target), StandardCharsets.UTF_8).equals(csv), "atomic write content matches");
            check(Files.list(dir.resolve("nested")).count() == 1, "no temp files left behind");
            recorder.clear();
            check(recorder.rowCount() == 0 && !recorder.isTruncated(), "clear resets cap");
        } finally {
            Files.deleteIfExists(dir.resolve("nested/match.csv"));
            Files.deleteIfExists(dir.resolve("nested"));
            Files.deleteIfExists(dir);
        }
    }

    private static List<TelemetrySample> faultRun() {
        List<TelemetrySample> rows = new ArrayList<>();
        rows.add(row(0, 12.40, 5.0, a(2.0), a(120.0)));
        rows.add(row(100, 9.50, 30.0, a(2.0), a(120.0)));
        rows.add(row(200, 9.20, 12.0, a(9.5), a(5.0)));
        rows.add(row(300, 9.80, 12.0, a(9.6), a(10.0)));
        rows.add(row(400, 12.00, 12.0, a(13.0), a(5.0)));
        rows.add(row(500, 12.10, 12.0, a(9.4), a(8.0)));
        rows.add(row(600, 12.10, 4.0, a(1.0), a(100.0)));
        return rows;
    }

    private static void testAnalyzer() {
        List<TelemetrySample> rows = faultRun();
        PostMatchAnalyzer analyzer = new PostMatchAnalyzer();
        PostMatchAnalyzer.Report report = analyzer.analyze(rows);
        check(report.samples == 7, "all rows counted");
        check(hasCode(report, "BROWNOUT_DIP") && hasCode(report, "LOOP_OVERRUN") && hasCode(report, "MOTOR_STALL"), "fault signatures found");
        check(!hasCode(report, "VOLTAGE_SAG"), "sag suppressed when dip already reported");
        check(report.score == 43 && report.grade.equals("F"), "penalty math and grade");
        check(report.overruns == 1 && Math.abs(report.minVoltage - 9.20) < 1e-9, "metrics accurate");
        for (PostMatchAnalyzer.Finding f : report.findings) {
            if (f.code.equals("BROWNOUT_DIP")) check(f.startMs == 100 && f.endMs == 300 && f.severity.equals("critical"), "brownout window and severity");
            if (f.code.equals("MOTOR_STALL")) check(f.startMs == 200 && f.endMs == 500 && f.severity.equals("critical"), "stall window and peak");
        }
        String text = report.toText();
        check(text.contains("score 43/100") && text.contains("BROWNOUT_DIP") && text.contains("Free the stalled mechanism"), "text report complete");

        List<TelemetrySample> shuffled = new ArrayList<>(rows);
        Collections.reverse(shuffled);
        shuffled.add(null);
        shuffled.add(row(700, Double.NaN, 5.0, a(0), a(0)));
        PostMatchAnalyzer.Report reordered = analyzer.analyze(shuffled);
        check(reordered.samples == 7 && reordered.score == 43, "sorting and invalid rows tolerated");

        List<TelemetrySample> clean = Arrays.asList(row(0, 12.5, 6.0, a(1.0), a(150.0)), row(100, 12.4, 15.0, a(1.0), a(150.0)));
        PostMatchAnalyzer.Report good = analyzer.analyze(clean);
        check(good.score == 100 && good.grade.equals("A") && good.findings.isEmpty(), "clean run passes");
        check(good.advice.size() == 2 && good.advice.get(1).contains("very short"), "short-run advice appended");

        List<TelemetrySample> sagRows = Arrays.asList(row(0, 12.6, 5.0, a(1.0), a(100.0)), row(100, 10.2, 5.0, a(1.0), a(100.0)), row(200, 12.5, 5.0, a(1.0), a(100.0)), row(300, 10.2, 5.0, a(1.0), a(100.0)));
        PostMatchAnalyzer.Report sag = analyzer.analyze(sagRows);
        check(hasCode(sag, "VOLTAGE_SAG") && sag.score == 90 && sag.grade.equals("A"), "sag-only penalty");

        List<TelemetrySample> split = Arrays.asList(row(0, 12.0, 5.0, a(1), a(100)), row(100, 9.5, 5.0, a(1), a(100)), row(200, 12.0, 5.0, a(1), a(100)), row(300, 12.0, 5.0, a(1), a(100)), row(400, 9.4, 5.0, a(1), a(100)), row(500, 12.0, 5.0, a(1), a(100)));
        PostMatchAnalyzer.Report twoDips = analyzer.analyze(split);
        int dips = 0;
        for (PostMatchAnalyzer.Finding f : twoDips.findings) if (f.code.equals("BROWNOUT_DIP")) dips++;
        check(dips == 2 && twoDips.score == 55 && twoDips.grade.equals("D"), "separate dips scored with cap");

        List<TelemetrySample> shortStall = Arrays.asList(row(0, 12.0, 5.0, a(1), a(100)), row(100, 12.0, 5.0, a(12), a(0)), row(200, 12.0, 5.0, a(12), a(0)), row(300, 12.0, 5.0, a(1), a(100)));
        check(!hasCode(analyzer.analyze(shortStall), "MOTOR_STALL"), "stall under minimum duration ignored");
        check(analyzer.analyze(null).samples == 0 && analyzer.analyze(new ArrayList<TelemetrySample>()).grade.equals("N/A"), "empty inputs handled");
        boolean threw = false;
        try { new PostMatchAnalyzer(0, 8, 40, 24, 250); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "invalid thresholds rejected");
    }

    public static void main(String[] args) throws Exception {
        testSamplesAndRecorder();
        testAnalyzer();
        System.out.println("BlackBoxSelfTest passed " + checks + " checks");
    }
}
