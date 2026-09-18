# Match Black Box Telemetry Recorder

> FTC teams often discover brownouts, stalled mechanisms and slow control loops only after the match telemetry has vanished. Match Black Box samples four drive motors, battery voltage and loop time into a CSV on the Robot Controller, then prints a scored post-match report with exact dip, stall and overrun windows.

**Stack:** FTC - Java

**Status:** v0.14.0 development checkpoint (2026-09-18)

## Recent checkpoints
- v0.9.0 (2024-07-16): Add drop-in FTC teleop OpMode sampling four motors and exporting CSV
- v0.10.0 (2024-07-22): polish Add live recorder telemetry and clamped motor control to OpMode implementation notes in DEVLOG
- v0.11.0 (2024-08-23): Add live recorder telemetry and clamped motor control to OpMode
- v0.12.0 (2024-08-30): review Add first self-test for CSV rows, retention cap and fault report implementation notes in DEVLOG
- v0.13.0 (2026-09-13): Add first self-test for CSV rows, retention cap and fault report
- v0.14.0 (2026-09-18): polish Harden analyzer inputs with configurable validated thresholds and short-run advice implementation...

## Next milestone
- v0.15.0: Harden analyzer inputs with configurable validated thresholds and short-run advice
