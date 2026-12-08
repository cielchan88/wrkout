# Wrkout

An Android workout planner for home and gym, written in Kotlin and Jetpack Compose. The feature set follows the Muscle Monster Workout Planner listing on Google Play: a personalized plan from a short questionnaire, home and gym workouts, an exercise library, a 21-day challenge and progress tracking. The branding, code and content are original.

**[Download the latest APK](https://github.com/cielchan88/wrkout/releases/latest/download/wrkout.apk)** (Android 8.0+). Allow "Install unknown apps" when asked. Every push to the default branch is tested, built and published as a new [release](https://github.com/cielchan88/wrkout/releases).

| Onboarding | Plan | Custom plan | Your week |
|---|---|---|---|
| ![](docs/screenshots/01_onboarding_goal.png) | ![](docs/screenshots/04_plan.png) | ![](docs/screenshots/15_custom_plan_edited.png) | ![](docs/screenshots/16_plan_custom.png) |
| **Workouts** | **Workout detail** | **Exercises** | **Exercise detail** |
| ![](docs/screenshots/05_workouts.png) | ![](docs/screenshots/06_workout_detail.png) | ![](docs/screenshots/07b_library_search.png) | ![](docs/screenshots/08_exercise_detail.png) |
| **Player** | **Rest timer** | **Progress** | **21-day challenge** |
| ![](docs/screenshots/09_player.png) | ![](docs/screenshots/10_rest.png) | ![](docs/screenshots/12_progress.png) | ![](docs/screenshots/13_challenge.png) |

## Features

- **Onboarding (5 steps).** You pick a goal (build muscle, lose weight, get stronger), a level, home or gym, the equipment you own, days per week (2–6) and session length (20–60 min).
- **Personalized weekly plan.**
  - The split depends on days per week: full body for 2–3 days, upper/lower for 4, PPL plus upper/lower for 5, and PPL twice for 6.
  - Sets, reps and rest come from your goal. Exercises are filtered by your equipment and level.
  - The standard moves (bench and incline press, rows, pulldowns, squats, deadlifts, shrugs and so on) are picked ahead of their variations. Days and shuffles rotate through all of them. Pull days include a traps exercise.
  - The flat and incline bench press are beginner moves. Barbell squats, deadlifts, rows and overhead presses start at intermediate.
  - Each session is trimmed to fit the length you chose.
  - **Shuffle exercises** generates a new variation.
- **Custom plan.** Choose the muscles for each weekday yourself, for example chest, shoulders and triceps on Monday, legs on Wednesday, and back and biceps on Friday.
  - One-tap presets fill a day: Push, Pull, Legs, Upper, Full body, Core, Cardio and Rest. Days with nothing picked are rest days.
  - Each day's session is built from your picks, equipment, level and session length. Small muscle pools (for example shoulders with no equipment) are topped up with moves that also work that muscle.
  - The editor warns when the same muscles land on back-to-back days or when the week has no rest day.
  - Open it from **Plan → Customize days** or **Settings**. You can switch back to the automatic plan at any time; your custom days are kept.
- **90 ready-made workouts.** They cover 10 focuses (full body, upper, lower, abs, chest, back, arms, shoulders, legs, HIIT). Each comes in three settings (no equipment, dumbbells, gym) and three levels.
- **Exercise library.** 168 exercises (70 need no equipment), with step-by-step instructions and your personal history, plus filters by muscle and equipment.
  - Search matches every word you type, in any order, against the name, the main muscle, the equipment and common nicknames. "incline bench press" finds the barbell and dumbbell versions, "traps" finds the shrugs, and "db row", "pullups" and "rdl" also work.
  - Traps are a muscle group of their own, with dumbbell, barbell, cable and band shrugs, scapular pull-ups and wall angels.
- **Animated illustration for every exercise.** Each of the 168 exercises has a looping figure that shows the movement and the equipment, with the worked muscles shaded on the body. It appears in the exercise detail, the player, and the rest timer (as a preview of the next exercise). Lists show a still of the key position.
  - Hands and feet swing on arcs around the shoulder and hip, as real limbs do, instead of sliding in straight lines. Movements ease in and out, and the body pivots over planted feet in moves such as push-ups and inchworms.
  - Limbs are tapered, the far-side arm and leg are dimmed for depth, and the figure casts a floor shadow.
- **Guided workout player.**
  - Steps through each set and tracks reps and weight. Weight is prefilled from your last session.
  - Countdown for timed holds, an automatic rest timer with a beep, +15 s, skip rest and skip exercise.
  - Keeps the screen awake during a session.
- **21-day challenge.** 21 progressive sessions that use your equipment, unlocked one day at a time.
- **Kilograms or pounds.** Pick kg or lbs in Settings or on the schedule step. Every set is stored in kilograms, so switching converts all past workouts on screen without rounding them away.
- **Progress.** Streak, workouts per week against your goal, sets per muscle over the last 30 days, personal records (Epley estimated 1RM), and history with per-set detail.
- **Offline and private.** Everything is saved to one local JSON file. There is no account and no network access.

## Differences from the original app

- **Stylized figures instead of filmed demos.** The original's videos are licensed media, so none are copied. Wrkout draws its own 2D figures in code (`ui/figure/`): a jointed body posed by keyframes, with simple props. They show the movement clearly, but they are not photo-real, and they cannot show fine detail such as grip width or how the head should be held. A few movements are shown from the front or from above (for example lateral raise, shrugs, archer push-up, fire hydrant and reverse snow angel), where a side view would hide the motion.
- **No AI.** Plans come from fixed, testable rules (`PlanGenerator.kt`). They are not generated by an ML model.
- **No subscriptions, paywall, meal plans, accounts or cloud sync.**

## Build

Requires JDK 17+ and the Android SDK (platform 35).

```bash
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew assembleDebug          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # plan generator, search, stats, illustration geometry and a Robolectric UI-flow test
```

`DemoGeometryTest` checks that every exercise has an illustration, that limbs reach their targets and that no frame, including the in-between frames, dips below the floor. `DemoSheetTest` renders every illustration to contact sheets in `app/build/demo-sheets/` for visual review. `DemoMotionTest` renders in-between frames as film strips in `app/build/demo-motion/`. Pass `-Dsheet=id1,id2` or `-Dmotion=id1,id2` to render only some exercises.

The UI-flow test (`UiFlowTest`) runs this path: onboarding → plan → workouts → exercise search ("incline bench press", "shrug") → exercise detail → one logged set → rest → save → progress → challenge → custom plan (Monday push, Wednesday legs, Friday pull) → plan → settings (switch to lbs) → schedule step → progress, checked in pounds. It writes screenshots to `app/build/screenshots/`. `UiFlowSmallScreenLargeFontTest` runs the same path on a 360 dp-wide phone with the system font at 130%, where tight layouts break first, and saves its screenshots to `app/build/screenshots/small-screen-large-font/`.

## Structure

```
app/src/main/java/fit/wrkout/app/
  data/        Models, ExerciseDb (168 exercises), ExerciseSearch, PlanGenerator (automatic and custom plans), Catalog + Challenge, Stats, Repository (JSON)
  ui/          WrkoutApp (navigation), Components, theme/
  ui/figure/   Exercise illustrations: Rig (2D body + IK), Props, ExerciseFigure (renderer), Demos* (keyframes for all 168)
  ui/screens/  Onboarding, Plan, CustomPlan, Workouts, Library, Player, Progress, Challenge, Settings
```
