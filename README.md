# Match Black Box Telemetry Recorder

> FTC teams often discover brownouts, stalled mechanisms and slow control loops only after the match telemetry has vanished. Match Black Box samples four drive motors, battery voltage and loop time into a CSV on the Robot Controller, then prints a scored post-match report with exact dip, stall and overrun windows.

**Stack:** FTC - Java

**Status:** v0.7.0 development checkpoint (2023-06-13)

## Recent checkpoints
- v0.2.0 (2019-12-09): summarize Implement bounded CSV recorder with safe cell escaping implementation notes in DEVLOG
- v0.3.0 (2021-08-20): Implement bounded CSV recorder with safe cell escaping
- v0.4.0 (2021-10-20): Write CSV snapshots atomically with temp-file cleanup
- v0.5.0 (2023-04-21): Add telemetry metrics and brownout dip detection to analyzer
- v0.6.0 (2023-06-04): Detect motor stalls, voltage sag and slow control loops in analyzer
- v0.7.0 (2023-06-13): record Score match health with penalties, grade, advice and text report implementation notes in DEVLOG

## Next milestone
- v0.8.0: Score match health with penalties, grade, advice and text report
