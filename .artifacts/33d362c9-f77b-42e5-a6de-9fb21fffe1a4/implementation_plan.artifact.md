# Implementation Plan - Clean Code and Delete Dead Code

This plan aims to improve the codebase by removing unused code (dead code), fixing warnings, and applying clean code principles across several key files in the `DragonAIStudy` project.

## Proposed Changes

### [Dead Code Removal]

#### [MODIFY] [DatabaseHelper.java](file:///C:/DragonAIStudy/app/src/main/java/com/chuong/dragonaistudy/data/DatabaseHelper.java)
- Remove unused `findCachedAnswer` method.
- Update `saveUser` to reflect that its return value is not used (or ensure it's used if appropriate, but removing it if truly dead).

#### [MODIFY] [GeminiService.java](file:///C:/DragonAIStudy/app/src/main/java/com/chuong/dragonaistudy/network/GeminiService.java)
- Remove unused `modelId` parameter from `systemPrompt`.
- Remove redundant null/empty checks for `apiKey` if it's always initialized.

#### [General]
- Remove unused imports across all modified files.

### [Code Style & Best Practices]

#### [MODIFY] [MainActivity.java](file:///C:/DragonAIStudy/app/src/main/java/com/chuong/dragonaistudy/activity/MainActivity.java)
- Convert statement lambdas to expression lambdas.
- Replace deprecated `Locale` constructor and `getBitmap`.
- Use `Objects.equals()` for mode comparisons.
- Move hardcoded strings to `strings.xml`.
- Convert `if` to `switch` for TTS status.

#### [MODIFY] [MemeVaultActivity.java](file:///C:/DragonAIStudy/app/src/main/java/com/chuong/dragonaistudy/activity/MemeVaultActivity.java)
- Fix potential NullPointerExceptions when unboxing `Integer` from maps.
- Replace `Collections.sort()` with `List.sort()`.
- Address `notifyDataSetChanged()` usage if possible.

#### [MODIFY] [GeminiService.java](file:///C:/DragonAIStudy/app/src/main/java/com/chuong/dragonaistudy/network/GeminiService.java)
- Extract methods for JSON object creation to improve readability of large methods.
- Convert `if` to `switch` for error code handling.

### [Resources]

#### [MODIFY] [strings.xml](file:///C:/DragonAIStudy/app/src/main/res/values/strings.xml)
- Add strings moved from Java files.

## Verification Plan

### Automated Tests
- Run existing unit tests (if any) to ensure no regressions.
- Build the project to verify no syntax errors were introduced.

### Manual Verification
- Deploy the app to a device/emulator.
- Verify basic functionality:
    - Main activity (TTS, mode switching, questions).
    - MemeVault (viewing cards, sorting).
    - Database operations (history, bookmarks).
    - AI responses (Gemini integration).
