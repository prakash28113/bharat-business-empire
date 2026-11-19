# Rate unit compatibility

The approved handoff uses per-minute rates. Existing `GameContent`, `Simulation`, `Economy` and saved values retain their original per-second time base. `FinanceDisplay.perMinute` multiplies the displayed rate by 60 using decimal arithmetic. Settlement continues to multiply per-second income by elapsed seconds. No save migration is required for this presentation conversion.

Do not divide existing content rates by 60 or relabel raw rates as `/min`: either would reduce displayed or actual earnings incorrectly. All existing native rate labels now use the shared converter. Payroll is part of the displayed operating costs; net income subtracts it once.

The actual handoff changes to offline efficiency, fixed-deposit terms and complete financial schedules are separate unfinished gameplay work. Current offline efficiency remains explicitly shown as 50%, rather than claiming the handoff's 60%/80% rules have been implemented.

Visual QA at large fonts and very large balances remains pending on Android.
