# Match Black Box Telemetry Recorder

FTC teams often discover brownouts, stalled mechanisms and slow control loops only after the match telemetry has vanished. Match Black Box samples four drive motors, battery voltage and loop time into a CSV on the Robot Controller, then prints a scored post-match report with exact dip, stall and overrun windows.

**Stack:** FTC - Java  
**Edition:** Public  
**Maintainer:** Alpha Insiders

## Features
- Drop-in FTC LinearOpMode that records four motors, voltage and loop timing every 50 ms with a row cap
- CSV writer with formula-injection neutralization, atomic temp-file replacement and offline replayable rows
- Post-match analyzer detects brownout dips, voltage sag, motor stalls and loop overruns with severity, score and advice
- Plain-Java self-test covering CSV escaping, atomic writes, unordered samples and threshold edge cases

## Quick start
```bash
Copy TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox into your FTC TeamCode module and register MatchBlackBoxOpMode. Offline core check: javac -d out TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox/TelemetrySample.java TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox/CsvTelemetryRecorder.java TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox/PostMatchAnalyzer.java tools/BlackBoxSelfTest.java && java -cp out BlackBoxSelfTest. CSV files land in the Robot Controller app files dir under blackbox/.
```

## Project layout
- `CHANGELOG.md`
- `LICENSE`
- `README.md`
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox/CsvTelemetryRecorder.java`
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox/MatchBlackBoxOpMode.java`
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox/PostMatchAnalyzer.java`
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/blackbox/TelemetrySample.java`
- `VERSION`
- `docs/DEVLOG.md`
- `tools/BlackBoxSelfTest.java`

## Versioning
This repository follows a versioned commit timeline: each commit in the history records a concrete milestone, starting from 0.1.0 up to v1.0.0. See `CHANGELOG.md` for the full release timeline.

## License
MIT © 2026 Alpha Insiders
