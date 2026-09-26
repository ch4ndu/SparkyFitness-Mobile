# SparkyFitness-Mobile Agent Instructions

This repository is a Kotlin Multiplatform Compose mobile health app. Read this file first, then load only the referenced documents that match the task.

## Default Engineering Gate

Before calling any coding task complete, verify the delivered work against the user's actual request.

- Re-read the latest user request and the constraints added during the task.
- Check each named behavior, screen, flow, and platform path against the implementation.
- For UI work, trace the exact clicks/actions the user mentioned and confirm they are wired, not just that the project compiles.
- Treat build/compile success as necessary but not sufficient.
- If anything remains incomplete or descoped, state it explicitly and continue working unless the user has explicitly accepted the gap.
- Final responses should separate request verification from build/compile verification.

## General Architecture References

The following files distill reusable guidance from sibling repositories in `/Users/murali/Private/GitHub`. Project-specific rules were intentionally removed.

| Purpose | Local file |
| --- | --- |
| General agent workflow rules | `docs/ai/imported/general-agent-rules.md` |
| General KMP Compose architecture rules | `docs/ai/imported/general-kmp-compose-architecture.md` |

## When To Load Reference Files

- For KMP architecture, source layout, dependency flow, platform seams, navigation, or data/domain/UI layering, load `docs/ai/imported/general-kmp-compose-architecture.md`.
- For implementation discipline, review stance, scoping, Kotlin style, and verification expectations, load `docs/ai/imported/general-agent-rules.md`.
- Treat reference files as guidance, not as direct rules when they conflict with this app's current source layout or the latest user request.

## Local Rules

- Read existing code before editing; follow local patterns over inventing new ones.
- Prefer `commonMain`; use platform code only when shared code cannot reasonably handle the behavior.
- Keep changes scoped to the user's request.
- Never use Kotlin `!!`; use safe calls, early returns, defaults, or smart-cast locals.
- After Gradle verification, stop daemons with `./gradlew --stop` before finishing when practical.
