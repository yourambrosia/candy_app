# Final Logic Fixes & Step Goal Refinement

Fix the artificial step addition logic to be persistent, update the goal limit to 99,999, and further polish the Expressive typography.

## User Review Required

> [!IMPORTANT]
> - **Step Logic Overhaul**: I am switching to a **delta-based** tracking system. Instead of calculating today's steps from the absolute sensor value, the app will now track changes in the sensor value and add those "deltas" to the database. This makes manual additions permanent and immune to being "overwritten" by the sensor.
> - **Goal Limit**: The maximum step goal is now exactly **99,999**.
> - **Pause Behavior**: Steps taken while the app is paused will be permanently ignored (discarded).

## Proposed Changes

### 1. Tracking Logic

#### [MODIFY] [StepRepository.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/StepRepository.kt)
- Remove the "start of day" absolute value logic.
- Add `addSteps(count: Int)` which directly increments today's steps in the database.
- Keep `isPaused()` and `setPaused()` for service control.

#### [MODIFY] [StepTrackerService.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/service/StepTrackerService.kt)
- Implement delta logic:
    - On every sensor event, calculate `delta = currentSensorValue - lastSensorValue`.
    - If `delta < 0`, assume a reboot and use `currentSensorValue` as the delta.
    - Update `lastSensorValue` in preferences.
    - If **not paused**, call `repository.addSteps(delta)`.

### 2. UI & Typography

#### [MODIFY] [MainScreen.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/MainScreen.kt)
- **Goal Dialog**:
    - Update the limit to **99,999**.
    - Ensure manual input and buttons are capped at this value.
- **Typography**:
    - Use the `titleLarge` or `headlineLarge` roles for labels more aggressively.
    - Ensure the step counter uses a massive `displayLarge` with `FontWeight.Black`.
    - Make sure the "of 99,999 steps" text is also bold and distinct.

### 3. Verification Plan

#### Automated Tests
- `./gradlew assembleDebug` to ensure no regression.

#### Manual Verification
- **Step Addition Test**: Add 500 steps manually, then "walk" (simulate sensor increase) and verify the 500 steps remain.
- **Limit Test**: Verify the dialog doesn't allow setting a goal of 100,000 or more.
- **Pause Test**: Pause the app, walk, unpause, and verify that the steps taken during pause were NOT added.
- **Visual Check**: Verify that fonts look even more bold and "Pixel-like".
