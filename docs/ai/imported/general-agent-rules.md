# General Agent Rules

These rules were distilled from sibling Kotlin Multiplatform Compose projects. Project-specific rules from those repositories were intentionally removed.

## Working Style

- Read existing code before editing; follow local patterns over inventing new ones.
- Prefer the smallest change that fully solves the requested problem.
- Keep edits scoped to the user's request. Do not refactor unrelated code while passing through an area.
- If a request or code path is ambiguous enough to change the implementation meaningfully, state the uncertainty and ask.
- Reuse existing composables, utilities, models, service APIs, strings, colors, and dimensions before creating new ones.
- Do not add speculative features, configuration, abstractions, or extensibility.
- Remove only imports, variables, functions, and files made obsolete by your own change.

## Kotlin Discipline

- Prefer common Kotlin and Compose code when it can reasonably handle the behavior.
- Use platform-specific code only for platform APIs, permissions, lifecycle hooks, system back handling, storage, health providers, or UI integrations that cannot live in common code.
- Never use Kotlin `!!`; use safe calls, early returns, defaults, or smart-cast locals.
- Keep nullable handling explicit at boundaries where platform APIs or external services can fail.

## Verification

- Treat build/compile success as necessary but not sufficient.
- For UI work, trace the requested clicks/actions and confirm they are wired.
- For bug fixes, prefer a reproducing test or a focused verification path.
- For refactors, preserve behavior and run relevant compile/tests before claiming completion.
- If verification cannot be run, state that explicitly with the remaining risk.
