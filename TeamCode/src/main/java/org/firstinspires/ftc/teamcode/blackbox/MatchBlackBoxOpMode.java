package org.firstinspires.ftc.teamcode.blackbox;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

@TeleOp(name = "Match Black Box", group = "Diagnostics")
public class MatchBlackBoxOpMode extends LinearOpMode {
    private static final String[] MOTOR_NAMES = {"fl", "fr", "bl", "br"};
    private static final int MAX_ROWS = 18000;
    private static final long SAMPLE_PERIOD_MS = 50L;
    private static final long TELEMETRY_PERIOD_MS = 500L;

    @Override
    public void runOpMode() {
        DcMotorEx[] motors = new DcMotorEx[MOTOR_NAMES.length];
        int found = 0;
        for (int i = 0; i < MOTOR_NAMES.length; i++) {
            try {
                DcMotor raw = hardwareMap.get(DcMotor.class, MOTOR_NAMES[i]);
                if (raw instanceof DcMotorEx) {
                    motors[i] = (DcMotorEx) raw;
                    found++;
                }
            } catch (RuntimeException ignored) {
                motors[i] = null;
            }
        }
        CsvTelemetryRecorder recorder = new CsvTelemetryRecorder(MOTOR_NAMES.length, MAX_ROWS);
        telemetry.addData("Black Box", "Motors " + found + "/" + MOTOR_NAMES.length + " | battery " + String.format(Locale.US, "%.2f V", readVoltage()));
        telemetry.addData("Loop", "Tank drive with sticks; swap in your own control loop and keep recorder.addSample calls.");
        telemetry.update();
        waitForStart();
        long startNs = System.nanoTime();
        long lastNs = startNs;
        long nextSampleMs = 0L;
        long lastTelemetryMs = -TELEMETRY_PERIOD_MS;
        while (opModeIsActive()) {
            double left = -gamepad1.left_stick_y;
            double right = -gamepad1.right_stick_y;
            setPower(motors[0], left);
            setPower(motors[1], right);
            setPower(motors[2], left);
            setPower(motors[3], right);
            long nowNs = System.nanoTime();
            double loopMs = (nowNs - lastNs) / 1000000.0;
            lastNs = nowNs;
            long tMs = (nowNs - startNs) / 1000000L;
            if (tMs >= nextSampleMs) {
                double[] currents = new double[MOTOR_NAMES.length];
                double[] velocities = new double[MOTOR_NAMES.length];
                for (int i = 0; i < motors.length; i++) {
                    if (motors[i] == null) continue;
                    try {
                        currents[i] = motors[i].getCurrent(CurrentUnit.AMPS);
                        velocities[i] = motors[i].getVelocity();
                    } catch (RuntimeException ignored) {
                        currents[i] = 0.0;
                        velocities[i] = 0.0;
                    }
                }
                recorder.addSample(new TelemetrySample(tMs, readVoltage(), loopMs, "teleop", currents, velocities));
                nextSampleMs = tMs + SAMPLE_PERIOD_MS;
            }
            if (tMs - lastTelemetryMs >= TELEMETRY_PERIOD_MS) {
                lastTelemetryMs = tMs;
                telemetry.addData("Black Box", "samples " + recorder.rowCount() + (recorder.isTruncated() ? " (cap reached)" : "")
                    + " | " + String.format(Locale.US, "%.2f V", readVoltage()));
                telemetry.update();
            }
            idle();
        }
        for (DcMotorEx motor : motors) setPower(motor, 0.0);
        PostMatchAnalyzer.Report report = new PostMatchAnalyzer().analyze(recorder.samples());
        String saved = save(recorder);
        telemetry.clearAll();
        telemetry.addData("Black Box CSV", saved);
        for (String line : report.toText().split("\n")) telemetry.addLine(line);
        telemetry.update();
        sleep(2500);
    }

    private String save(CsvTelemetryRecorder recorder) {
        File base;
        try {
            base = hardwareMap.appContext != null ? hardwareMap.appContext.getFilesDir() : new File(System.getProperty("java.io.tmpdir", "."));
        } catch (RuntimeException e) {
            base = new File(System.getProperty("java.io.tmpdir", "."));
        }
        File dir = new File(base, "blackbox");
        long stamp = System.currentTimeMillis();
        String[] names = {"match-" + stamp + ".csv", "match-" + stamp + "-retry.csv"};
        String lastError = "unknown error";
        for (String name : names) {
            File target = new File(dir, name);
            try {
                recorder.writeTo(target.toPath());
                return target.getAbsolutePath() + " (" + recorder.rowCount() + " rows" + (recorder.isTruncated() ? ", capped" : "") + ")";
            } catch (IOException | RuntimeException e) {
                lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
        }
        return "save failed: " + lastError;
    }

    private void setPower(DcMotorEx motor, double power) {
        if (motor == null) return;
        try {
            motor.setPower(Math.max(-1.0, Math.min(1.0, power)));
        } catch (RuntimeException ignored) {
        }
    }

    private double readVoltage() {
        try {
            for (VoltageSensor sensor : hardwareMap.voltageSensor) {
                double volts = sensor.getVoltage();
                if (Double.isFinite(volts) && volts > 0.0) return volts;
            }
        } catch (RuntimeException ignored) {
        }
        return 12.0;
    }
}
