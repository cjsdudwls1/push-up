# Working in this repo

**Start with `docs/STATUS.md`**: what is shipped, what waits on whom, and the owner's open requests.

**The app is 너 푸시업 잘해?: pushups and a shared ranking** (2026-12-02/03, by the owner's decision,
to make money by aiming at one thing): 닉네임 → 홈 (한 번에 최대로 / 10세트) → 운동 → 랭킹 (한 번에 / 10세트
합계 / 누적) → a player's page with a turning trophy. It goes out as an update of 고양이 지켜줘 (same
package). The run is meant to feel like a game and be 통쾌: the count punches, shards fly, shouts slam in
at 5/10/20/30/50/100 (`Hype`), and the board's next person up is chased live (`Rivals`). The icon is a
rival in a sweatband sneering at you (`tools/pixel_icon.py`). Everything else — the cat, the shop, the gifts,
the ads, the pixel look, the other movements on screen — was taken out; it is in git history before
this change (the last commit with it is `b3e7320`). The detector still knows five movements; the app
uses only the pushup.

## Layout

- `core/` — pure Kotlin/JVM. Rep detection and calibration (`detect/`), the session rules
  (`workout/PushupWorkout`: a set ends 10 s after its last rep, ten sets rest a minute between them),
  the trophy's tier, the live chase and the shouts (`ranking/`). **No Android imports, ever.**
- `app/` — Android. CameraX, MediaPipe, Compose, DataStore. No database of its own.
- `supabase/schema.sql` — the shared ranking. One row per phone; the app reads the `leaderboard`
  view and writes through `submit_scores`, which only ever raises a number. There is no server of
  our own.

## The ranking

The build reads `pushup.supabaseUrl` / `pushup.supabaseKey` (in the repo's `gradle.properties`: the
publishable key is public by design) or `SUPABASE_URL` / `SUPABASE_KEY` (environment). Without them the app
works offline and says the ranking is not connected. The key is the project's public anon /
publishable key, never the service key. Each phone has a secret `device_id` (written with) and a
public `player_id` (shown and linked); the board never exposes the first. Cheating is not checked,
by the owner's decision (2026-12-02): keep it simple.

Each phone sends everything it holds every time (best set, best ten-set total, lifetime reps); the
function keeps the higher of what it has and what came, so a send that failed offline is simply
repeated on the next visit to the ranking.

## Running the tests

```bash
scripts/test-core.sh          # no Android SDK needed; ~20s
scripts/check-resources.sh    # duplicate/missing/misused <string>s; <1s
scripts/replay-trace.sh f.json  # a run recorded on a phone, replayed rep by rep; no SDK needed
scripts/install-android-sdk.sh [dir]  # the SDK :app needs, if Google's servers are reachable
./gradlew :app:assembleDebug  # needs the SDK
```

Maven Central answers 429 to a burst through this environment's proxy; `--max-workers=1` and a retry
get through.

`scripts/test-core.sh` mirrors `core/src` into a standalone Maven-Central-only Gradle build. Use it
constantly. `./gradlew :core:test` does *not* work without the Android SDK.

Run `check-resources.sh` before every push that touches `strings.xml`.

A merge to `claude/pushup-rpg-app-2xnr4o` ships: CI signs it and puts it on Play's internal track
(`docs/RELEASE.md`), and a `v*` tag sends it to production. Reword `distribution/whatsnew/whatsnew-ko-KR`
with any change a tester would notice.

## Rules that are load-bearing

**`:core` reads no clock and owns no randomness.** All time arrives as `PoseFrame.timestampMs` or
an `atMs` parameter, and nothing in it is random; anything that ever needs to be takes its
randomness as a parameter. This is what makes a whole session replayable from a recorded landmark
trace in a plain JVM test. Breaking it breaks every
test in the module.

**One component owns whether a rep counts.** The detector decides, using its calibrated range and
its anti-cheat checks, and hands the verdict down as a `RepEvent.Strike`. `PushupWorkout` counts the
strikes and never re-tests the depth. Two components applying their own thresholds is exactly how a
counter once ticked up while nothing happened.

**The overlay draws only what `:core` gives it.** `RenderSkeleton` contains bones whose endpoints
are both confidently visible, and joints that anchor a drawn bone. The renderer has no path to a
stray dot because it is never handed one. Do not add confidence checks in the UI; fix them in
`SkeletonBuilder`.

**A descriptor is validated on the rig, not on a fixture drawn to match it.** `Body3d` (core tests)
is one skeleton with real segment lengths, posed by joint angles and projected through a pinhole
camera; the primary signal, the joint check and the travel witness all come from that one body.
Run a new or changed movement through `MovementRigTest` from the floor, waist height and chest
height before believing its priors. Four descriptors shipped with the wrong sign or a witness that
could not move, and every hand-placed fixture agreed with them.

**The placement coach never contradicts the detector.** `PlacementCoach` says 좋아요 only when the
detector's own quality is OK and it has armed; every other line is geometry measured on the frame
the detector refused. Placement advice lives there and in one line per movement under the hub's chips —
not in paragraphs.

**A plank is read from the model's 3-D skeleton, not the picture.** From the head, all fours,
a knee plank and plain standing all line up down the image the way a plank does, and all of them
used to hold; side on, the picture-based frame collapsed and a real plank never held.
`PlankRigTest` pins every pose from the front, side, back and diagonal. World landmarks are
camera-aligned, so the phone's tilt is in them; `Body3d` reproduces that. The legs are taken from the
skeleton whether the camera sees them or not — from the head they are behind the body, from a phone
close by the side past the edge of the picture — and requiring them is why a real plank never held
on a phone. Unseen legs still gate the pose (a folded knee is not a plank) but are left out of the
form score, and the placement coach does not ask for them. With the feet past the edge and the
knees in the picture, the knees' height off the floor (elbow to shoulder is up; the lower of elbow and
wrist is the floor) can pass the legs instead of the model's guess at the shins, which read a real
side-on plank as bent. The arm check that tells a plank from standing is not asked of a torso past
level: from the head on the forearms the model put the elbow behind the shoulder half the time.
**A plank may be filmed with the phone on its side**, by the owner's decision (2026-10-02): side on,
the upright picture needed the phone too far away, and the wide one holds the body from 1.5-2 m. For
a plank (and a pushup, below), the run screen turns with the phone whatever the rotation lock says
(`FollowPhoneRotation`; the manifest keeps everything else upright), and the camera's use cases
follow the display's rotation (`CameraPreview`), so the model is always handed an upright picture.
`PlankRigTest` and `PlacementCoachTest` pin it from a phone on its side (`Body3d.Camera.landscape`).
**A pushup may be too**, by the owner's request (2026-10-28), for the same reason; the turning
screens are `FOLLOWS_PHONE_ROTATION`. Nothing in the detector changed for it — the side view and the
head-on reading count on the wide picture as on the upright one — and `MovementRigTest` and
`PlacementCoachTest` pin it from a phone on its side, side on and from the head.

**A single frame never moves the calibration.** The lite model misplaces a landmark for a frame —
a shoulder on the neck, the shoulders swapped — often enough to matter. A scale jump is a new subject
only once it has held (`BodyFrameTracker.SWITCH_CONFIRM_FRAMES`/`_MS`), a short shoulder line is a
turned torso only on its second frame, and the rest anchor is the median of a held stretch, never the
largest value seen. One stray frame once set a pushup's top at 2.38 against a real 1.5-1.8, and the
set stopped at one rep.

**A range whose top the body never reaches must be able to recover.** Arming needs the top band and
only a completed rep teaches the calibrator, so a top set too high — by a stray frame, a stale profile
or a prior that does not fit — is a trap that holds while the tracker says OK. Two ways out, both
guarded by the working joint's own 3-D angle so half reps cannot use them: a joint-confirmed lockout
completes the rep and re-arms, and the arming watchdog moves the top to where the user actually
turns around after two swings in `h` short of the band. The watchdog follows `h`, not the gauge;
read through the count line of the very range that was wrong, it missed at a phone's frame rate.
The bottom has the same trap and the same guard: two Shallow reps with the working joint fully bent
move the bottom up to them, and a rep refused as too fast that went all the way may *widen* the
range, never narrow it. Only a joint whose angle keeps closing to the bottom
(`JointAngleCheck.confirmsFullDepth`: dip, pull-up) is asked — a pushup's elbow and a squat's
knee are fully bent at half depth and cannot tell a half rep from a whole one.

**Real sets are replayed at a phone's frame rates.** `RealTraceTest` plays two sets recorded on a
phone — from nothing, from the stuck calibration the phone was left with, and from a stale profile —
at the recording's rate and at every second and third frame. A detector change that passes the rig
and fails there is not done. New recordings go in `core/src/test/resources/traces/`.

**Pull-ups and dips are read along the spine** (`AxisSource.TORSO`), not across the shoulder line:
at the distance a pull-up needs, the shoulder line is barely over the minimum scale from the front
and gone from the side. `HangingRigTest` pins front, side, back and diagonal.
The model's spine is longer against the limbs than the rig's (people stand at 0.7-0.8 of the rig's
`h`), so a prior that only fits the rig is a prior that never arms on a phone.
A pull-up counts when the shoulders reach the count line (`ExerciseDescriptor.hangsFromBar`), read
as their own rise in the picture since the top — as if the hands had stayed on the bar, which for a
pull they do. The gap and the elbow close the same whether the body rises to the bar or the hands
come down to the shoulders: arms bent overhead, folding them off the bar, reaching up to the bar and
letting go of it all counted, the last two at the start and end of every set on a phone
(2026-10-04). The strike waits for the shoulders rather than refusing at the line — from behind, the
wrists are lost behind the head at the top and read as falling — and a pull-up arms only with the
hands past the head (`BodyFrameState.farPastShoulders`), since by the sides they read as a dead hang.
With the hands held, the shoulders cannot rise without the elbows bending, so the elbow's 3-D angle
does not veto a pull-up (`RepSignal.jointVetoes`): filmed from the front it is the reading the model
has to guess. `HangingRigTest` pins the fakes from every view and a pull-up counting with the elbows
read straight; `RealTraceTest` the recorded sets (`pullup-reach-and-let-go-*.json.gz`). From the front
it is validated on the rig only: until a real set filmed from the front is in
`core/src/test/resources/traces`, ask the owner for one.
A dip is witnessed by the shoulders too, coming down to the hands on the bars
(`ExerciseDescriptor.shoulderTravel`), and its elbow's 3-D angle may not refuse a rep either: on a
phone with the full model, filmed from the front, the elbow read straighter at the bottom of honest
dips than at the top and refused three of four (`dip-front-full-model.json.gz` in `RealTraceTest`).

**A pushup filmed from the side is read in its side view** (`SideView`), by the owner's request.
Side on the shoulder line projects onto itself and has no scale, so once the shoulders have been
narrow against the torso for a second — never on one frame; from the head the lite model collapses
the shoulder line for single frames — the tracker reads the torso of the better-seen side instead,
and goes back once they open again. A switch starts the range over and the rep arms again. Side on
the range starts from the prior, never the stored profile, and a side-on set does not write the
profile: it is `h` from the head, and seeded from it a side-on set went 깊게 on as few as one rep in
eight and wrote its range over the head's. Side on, the reading is the shoulder-to-wrist distance
over the torso, not the separation along the torso's normal, which tilts with the body and read a
40% knee pushup as 22%; the witness is the shoulders coming down in the picture, because with the
head in line the nose never moves and a wave moves only the hands; and the range is anchored where
the body rests even inside the head-on prior's top band.
`MovementRigTest` pins it from the floor, waist and chest height, from either side and 60-75 degrees
off, on the toes and the knees, at 30 and 15 fps, with waves, holds and a turn mid-set. The view
turns at shoulders 0.55 of the torso, 55-60 degrees off from the floor, where the head-on reading
still counts; at 0.42 the band from 61 to 70 degrees fell between the views and a set there counted
one rep in eight. It is validated on the rig only: until a real side-on set is in
`core/src/test/resources/traces`, ask the owner for one (a screen recording through `tools/video_to_trace.py`: the
in-app recorder went with the cut-down of 2026-12-02).

**Line crossings are placed between frames.** A brisk rep crosses the whole count band in one or
two frames, and timing it frame to frame undercounted the descent by up to a frame — a 1-second
squat read as 760 points a second and was refused as TOO_FAST, more often the higher the frame
rate. `RepDetectorImpl.crossedAt` interpolates; any new timing taken off a line must use it.

**A line drawn for the user to aim at reads its value from `DetectorConfig`.** It must be the same
value the rep counter uses. Never hardcode 70 or 88 in a composable.

**Never punish a tracking failure.** Nothing counts while `PoseQuality != OK`, and nothing is lost for
it either: a set waits for its first rep however long that takes, and ends only 10 s after its last
counted rep or when the user taps 끝내기. Reps survive a loss — 끝내기 and back both bank the set
under way (`PushupWorkout.finish`).

**The trophy is decided in `:core`** (`TrophyTier.of`): the player's best place on any board — 1위
gold with rays, sparkles and a gem, 2위 silver, 3위 bronze, 4-10위 crystal, everyone else a cup in a
colour of their own from their id. `Trophy.kt` draws it as a body of revolution, so the turn shows in
the flutes, the star and the handles swinging round.

## Copy

Korean is the default locale. Voice is 해요체 — an encouraging training partner. 실패 does not appear
anywhere in the app. Every user-visible string lives in `app/src/main/res/values/strings.xml`.

## Before claiming something works

`:app` compiles here only when the environment's network reaches Google's servers. A build is a
compile check, not a phone: say which you have — a local build, CI, or neither.
