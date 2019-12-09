# Match Black Box Telemetry Recorder

> FTC teams often discover brownouts, stalled mechanisms and slow control loops only after the match telemetry has vanished. Match Black Box samples four drive motors, battery voltage and loop time into a CSV on the Robot Controller, then prints a scored post-match report with exact dip, stall and overrun windows.

**Stack:** FTC - Java

**Status:** v0.2.0 development checkpoint (2019-12-09)

## Recent checkpoints
- v0.1.0 (2019-12-05): Define immutable telemetry sample rows and CSV cell formatting
- v0.2.0 (2019-12-09): summarize Implement bounded CSV recorder with safe cell escaping implementation notes in DEVLOG

## Next milestone
- v0.3.0: Implement bounded CSV recorder with safe cell escaping
