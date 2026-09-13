import org.firstinspires.ftc.teamcode.blackbox.CsvTelemetryRecorder;
import org.firstinspires.ftc.teamcode.blackbox.PostMatchAnalyzer;
import org.firstinspires.ftc.teamcode.blackbox.TelemetrySample;

import java.util.ArrayList;
import java.util.Arrays;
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

    public static void main(String[] args) {
        TelemetrySample sample = row(50, 12.34, 6.25, a(1.5), a(220.0));
        check(sample.hasFiniteCore(), "finite sample accepted");
        check(!row(50, Double.NaN, 6.0, a(0), a(0)).hasFiniteCore(), "NaN voltage rejected");

        CsvTelemetryRecorder recorder = new CsvTelemetryRecorder(1, 2);
        check(recorder.addSample(sample), "first row accepted");
        check(recorder.addSample(row(100, 12.30, 600.0, a(2.0), a(210.0))), "second row accepted");
        check(!recorder.addSample(row(150, 12.20, 6.0, a(0), a(0))), "cap enforced");
        check(recorder.rowCount() == 2 && recorder.isTruncated(), "truncation flag set");
        String csv = recorder.toCsv();
        check(csv.startsWith("time_ms,voltage,loop_ms,mode,current_0,velocity_0\n"), "header matches motor count");
        check(csv.contains("50,12.3400,6.2500,teleop,1.5000,220.0000\n"), "row formatted");

        PostMatchAnalyzer.Report report = new PostMatchAnalyzer().analyze(faultRun());
        check(report.samples == 7, "all rows counted");
        check(hasCode(report, "BROWNOUT_DIP") && hasCode(report, "LOOP_OVERRUN") && hasCode(report, "MOTOR_STALL"), "fault signatures found");
        check(report.score == 43 && report.grade.equals("F"), "penalty math and grade");
        check(report.toText().contains("score 43/100"), "text report includes score");

        List<TelemetrySample> clean = Arrays.asList(row(0, 12.5, 6.0, a(1.0), a(150.0)), row(100, 12.4, 15.0, a(1.0), a(150.0)));
        PostMatchAnalyzer.Report good = new PostMatchAnalyzer().analyze(clean);
        check(good.score == 100 && good.grade.equals("A") && good.findings.isEmpty(), "clean run passes");

        System.out.println("BlackBoxSelfTest passed " + checks + " checks");
    }
}
