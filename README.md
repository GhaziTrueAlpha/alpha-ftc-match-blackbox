# Match Black Box Telemetry Recorder

> FTC teams often discover brownouts, stalled mechanisms and slow control loops only after the match telemetry has vanished. Match Black Box samples four drive motors, battery voltage and loop time into a CSV on the Robot Controller, then prints a scored post-match report with exact dip, stall and overrun windows.

**Stack:** FTC - Java

**Status:** v0.10.0 development checkpoint (2024-07-22)

## Recent checkpoints
- v0.5.0 (2023-04-21): Add telemetry metrics and brownout dip detection to analyzer
- v0.6.0 (2023-06-04): Detect motor stalls, voltage sag and slow control loops in analyzer
- v0.7.0 (2023-06-13): record Score match health with penalties, grade, advice and text report implementation notes in DEVLOG
- v0.8.0 (2024-03-20): Score match health with penalties, grade, advice and text report
- v0.9.0 (2024-07-16): Add drop-in FTC teleop OpMode sampling four motors and exporting CSV
- v0.10.0 (2024-07-22): polish Add live recorder telemetry and clamped motor control to OpMode implementation notes in DEVLOG

## Next milestone
- v0.11.0: Add live recorder telemetry and clamped motor control to OpMode
