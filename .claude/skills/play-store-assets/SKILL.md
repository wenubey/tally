---
name: play-store-assets
description: Regenerate the Google Play store screenshots for this app from the running app — seed realistic demo data on an emulator, put the status bar in demo mode, capture each screen, frame them with captions on the brand background, check them against Play's size rules and place them in app/src/main/play. Use when the UI changed visibly, when the user asks for new or better store screenshots, or before a release that changes what players see.
---

# Play Store assets

Store graphics live in `app/src/main/play/listings/en-US/graphics/` and are published by Gradle
Play Publisher. This skill rebuilds `phone-screenshots/1.png … 6.png` from the real app; the icon
(`icon/1.png`, 512×512) and feature graphic (`feature-graphic/1.png`, 1024×500) only change when the
brand does.

Scripts are in `scripts/` next to this file; `captions.json` holds the shot list and captions.
Work from the repo root and keep raw captures in a scratch folder, not in the repo.

## 1. Emulator and tools

- Use an emulator, never the user's phone (seeding replaces the app's data). If several devices are
  connected, `export ANDROID_SERIAL=<emulator-id>` (`adb devices -l`).
- Pillow for framing: `python3 -m venv "$SCRATCH/venv" && "$SCRATCH/venv/bin/pip" install -q pillow`.
- If typing into fields is needed, the on-screen keyboard can swallow `adb shell input text`;
  temporarily `adb shell ime disable <ime-id>` (list with `adb shell ime list -s`) and **re-enable it
  afterwards**. Restore every emulator setting you change.

## 2. Install, seed, demo mode

```bash
./gradlew installDebug
adb shell am start -W -n com.wenubey.tally/.MainActivity   # creates the database
python3 .claude/skills/play-store-assets/scripts/seed_tally_demo.py
.claude/skills/play-store-assets/scripts/demo_mode.sh on
adb shell am start -W -n com.wenubey.tally/.MainActivity
```

The seed gives four games: *Rummy night* (round 6, 4 players, target 500), *Yahtzee* (in progress,
to be finished on camera), *Uno* and *Scrabble* (finished). If the app's schema changed, update
`seed_tally_demo.py` first.

## 3. Capture

```bash
source .claude/skills/play-store-assets/scripts/adb_ui.sh
RAW="$SCRATCH/raw"
capture "$RAW" list                                   # games list, light theme
tap_by 'text="Rummy night"' 2.5;  capture "$RAW" scoreboard
tap_by 'content-desc="Sam: 255 points"' 2             # tapping a total opens the keypad
tap_by 'text="5"' 0.4; tap_by 'text="4"' 1;            capture "$RAW" keypad   # shows +54, not confirmed
adb shell input keyevent KEYCODE_BACK; sleep 1.5
tap_by 'text="Rounds"' 2;                              capture "$RAW" rounds
adb shell input keyevent KEYCODE_BACK; sleep 2
tap_by 'text="Yahtzee"' 2.5; tap_by 'content-desc="More options"'
tap_by 'text="Finish game"'; tap_by 'text="Finish"' 1.1; capture "$RAW" results   # mid-confetti
adb shell input keyevent KEYCODE_BACK; sleep 1.5
adb shell "cmd uimode night yes"; sleep 2.5
tap_by 'text="Rummy night"' 2.5;                       capture "$RAW" dark
adb shell "cmd uimode night no"
```

Labels come from the UI; run `ui_dump` to see what is on screen when a `tap_by` misses. The confetti
only falls when system animations are on (`adb shell settings get global animator_duration_scale`
is not `0`); with them off the app shows a still frame, which is fine for a screenshot.

**Look at every raw capture** (read the PNGs) before framing: wrong screen, a dialog such as
"System UI isn't responding", a keyboard, or debug data means recapture.

## 4. Frame and place

```bash
"$SCRATCH/venv/bin/python" .claude/skills/play-store-assets/scripts/frame_screenshots.py \
  --raw "$RAW" --captions .claude/skills/play-store-assets/captions.json \
  --out app/src/main/play/listings/en-US/graphics/phone-screenshots
```

Captions: two short lines at most, benefit first ("Big scores in two taps"), no feature jargon.
Edit `captions.json` to change wording or order; output files are numbered in that order.

## 5. Check against Play's rules

- 2–8 phone screenshots; each side 320–3840 px; long side ≤ 2 × short side (1080×1920 passes).
- PNG or JPEG, no alpha needed, ≤ 8 MB each.
- They must show the actual app. Re-check the AI asset declaration in Play Console if the way the
  images were produced changed.

Build a contact sheet and look at it before finishing. Then clean up: `demo_mode.sh off`, re-enable
any keyboard you disabled, and leave the emulator as you found it.

## 6. Publish (only with the user's go-ahead)

The images reach Play only when published. Commit them, then — after the user confirms, because it
changes the live store page —

```bash
ANDROID_PUBLISHER_CREDENTIALS="$(cat <path-to-service-account.json>)" ./gradlew publishReleaseListing
```

or let the next release carry them by running the same task from CI.
