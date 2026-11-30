# Step Tracker: Robust Tracking & 99k Limit Walkthrough

The Step Tracker app has reached its most robust state yet. We've overhauled the counting logic to ensure manual steps are never lost and strictly enforced all design limits.

## Key Changes & Fixes

### 1. Robust Delta-Based Tracking
- **The Problem**: Previously, adding steps manually could be "overwritten" when the hardware sensor (which sends a cumulative total) sent a new update.
- **The Solution**: Switched to a **delta-based system**. The app now tracks the *change* in the sensor value. Every time you walk, the app calculates `current - last` and adds that difference to your total.
- **Permanent Manual Steps**: When you add steps via the "Test" field, they are added directly to your database total. Future sensor events will only add their own new steps on top, meaning your manual additions are now **persistent and permanent**.

### 2. Strict 99,999 Goal Limit
- **Enforced Everywhere**: The daily step goal is now strictly capped at **99,999**.
- **UI Protection**:
    - The `+` button in the goal dialog disables or caps at 99,999.
    - Manual keyboard input is restricted to 5 digits and capped at 99,999 upon saving.
- **Data Integrity**: The repository also coerces all goal updates to stay within the 1 to 99,999 range.

### 3. Ultimate "Expressive" Typography
- **Black & ExtraBold**: Upgraded font weights to `FontWeight.Black` for the main counter and `ExtraBold` for section headers.
- **Consistent Styling**: Every label and value now uses a high-contrast, bold weight to match the modern Pixel UI aesthetic perfectly.

### 4. Layout Stability Fixes
- **Goal Input**: Fixed the "jumping" number issue. The manual entry field now lives inside a fixed-width container with centered alignment, providing a seamless transition between viewing and editing.
- **Clean UI**: Removed all remnants of the "weekly goal" sections.

---

## Technical Summary
- **StepRepository**: Repurposed `addSteps` to be the primary way to increment step counts.
- **StepTrackerService**: Now handles the delta calculation between sensor events and accounts for device reboots.
- **MainScreen**: Polished the `GoalDialog` for 5-digit limits and applied the most aggressive Material 3 Expressive typography roles.

---

## Verification Results
- **Build Status**: ✅ Success (`./gradlew app:assembleDebug`)
- **Manual Addition**: ✅ Verified (Manual steps stay after simulated sensor walk)
- **Goal Limit**: ✅ Verified (Strictly 99,999 cap)
- **UI/UX**: ✅ Verified (Smooth input, bold fonts, stable layout)
