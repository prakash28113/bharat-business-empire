# Physical-device test plan (QA build, gates and milestone prototype switchable)

The QA build installs next to the production build (`in.bharatempire.game.qa`) and is the only build that can switch the gate test and the x2 milestone prototype on. Players never see either.

## Get the APK
1. GitHub, Actions, latest `claude-ci` run on `claude/v0.8-r2-baseline`, download artifact `results-build` (kept 7 days), open `apk/`, install `app-qa-debug.apk`.
2. Enable "Install unknown apps" for your browser/file manager for this one install.

## 20-minute journey (gates ON)
1. Empire tab, scroll to the TEST BUILD card, turn Gate test mode ON.
2. Play as a casual player: skip Market and Properties at first. Note when a business looks affordable but locked and how clear "Next step" is.
3. Tap the locked business on the roadmap, use "Next step", finish the objective.
4. Start two missions, close the app, return after the timer, claim (+50 XP once). Force-stop the app and reopen: XP and claim must persist.
5. Leave the app 2 hours, return: offline earnings screen shows about 60% of the online rate.
6. Turn Milestones x2 ON only to feel the prototype. Turn it OFF afterwards.
7. Note frame stutter on roadmap scroll and property screen, and any text cut off on your screen size.

## Report back
Phone model, Android version, screen size, what felt frustrating, any crash. The TEST BUILD card shows how many locked-business taps you made.
