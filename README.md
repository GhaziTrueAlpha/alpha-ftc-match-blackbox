# Match Black Box Telemetry Recorder

> FTC teams often discover brownouts, stalled mechanisms and slow control loops only after the match telemetry has vanished. Match Black Box samples four drive motors, battery voltage and loop time into a CSV on the Robot Controller, then prints a scored post-match report with exact dip, stall and overrun windows.

**Stack:** FTC - Java

**Status:** v0.16.0 development checkpoint (2026-10-13)

## Recent checkpoints
- v0.11.0 (2024-08-23): Add live recorder telemetry and clamped motor control to OpMode
- v0.12.0 (2024-08-30): review Add first self-test for CSV rows, retention cap and fault report implementation notes in DEVLOG
- v0.13.0 (2026-09-13): Add first self-test for CSV rows, retention cap and fault report
- v0.14.0 (2026-09-18): polish Harden analyzer inputs with configurable validated thresholds and short-run advice implementation...
- v0.15.0 (2026-10-11): Harden analyzer inputs with configurable validated thresholds and short-run advice
- v0.16.0 (2026-10-13): document Expand self-test with unordered input, sag, split dips and threshold validation implementation...

## Next milestone
- v0.17.0: Expand self-test with unordered input, sag, split dips and threshold validation
