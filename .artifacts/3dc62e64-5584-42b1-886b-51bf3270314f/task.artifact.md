# Task Checklist: Final LaTeX & Math Precision Fix 🛠️📐

- [ ] **Phase 1: Refined Normalization (Delimiters Fix)**
    - [ ] Update `StudyRenderer.java`:
        - [ ] Improve `normalizeAndProtect` to convert `$ ... $` to `\( ... \)` and `$$ ... $$` to `\[ ... \]`.
        - [ ] Stop doubling backslashes (Markdown doesn't touch `\(` blocks usually, or we can handle it specifically).
        - [ ] Ensure currency like `$100` is ignored.
- [ ] **Phase 2: AI Prompt Precision**
    - [ ] Update `GeminiService.java` prompt:
        - [ ] Forbid `$` for simple equations (1+1=2) and single numbers.
        - [ ] Forbid `\text{...}` for simple units (cm, m2). Use Unicode.
        - [ ] Strict rule: Only use Math blocks for complex formulas.
- [ ] **Phase 3: Visual Audit & Verification**
    - [ ] Verify: `1 + 1 = 2` shows as plain text.
    - [ ] Verify: `$V = \frac{4}{3}\pi r^3$` renders perfectly.
    - [ ] Verify: `$10 \text{cm}$` renders without raw text.
    - [ ] Successful Debug Build.
