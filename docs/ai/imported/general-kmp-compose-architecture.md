# General KMP Compose Architecture Rules

These architecture rules were distilled from sibling Kotlin Multiplatform Compose projects. Project-specific technologies and feature rules were intentionally removed.

## Shared-First Structure

- Prefer `commonMain` for models, domain logic, state shaping, screen state, and reusable Compose UI.
- Use `androidMain`, `iosMain`, or other platform source sets only when code needs platform APIs or platform-specific behavior.
- Use `expect`/`actual` for narrow platform seams such as permissions, system back handling, native health APIs, storage paths, notifications, or platform view bridges.
- Keep platform implementations thin. Common code should own app behavior whenever practical.

## Layering

Use this dependency direction for new or reorganized code:

```text
data/service/provider -> domain/usecase/action -> viewmodel/state -> ui/composables
```

- Data or service layers own external API calls, local persistence, platform provider adapters, and DTO-to-shared-model mapping.
- Domain logic owns read UseCases and write Actions when behavior becomes non-trivial or shared across screens.
- ViewModels or screen state owners shape data for a screen and expose UI-ready state.
- UI renders state and sends events. Filtering, sorting, grouping, mapping, and expensive projections should not live in composables unless trivial and local.
- Screens should not reach directly into repositories or platform providers when a UseCase, Action, ViewModel, or service abstraction already exists.

## Source Layout

Organize shared code by ownership instead of keeping files flat in the root package:

```text
composeApp/src/commonMain/kotlin/.../
├── data/          # Services, providers, repositories, platform-facing adapters
├── domain/        # Shared projection logic plus usecase/ and action/
├── model/         # Shared data models and UI state value models
├── platform/      # expect declarations for narrow platform seams
├── ui/
│   ├── component/ # Reusable composables
│   ├── screen/    # Screen-level composables
│   └── theme/     # Color, typography, dimensions, and theme wrapper
├── util/          # Formatting and small cross-layer utilities
└── viewmodel/     # Screen or app state owners
```

- Android and iOS `actual` implementations should mirror the common package where practical, such as `data/` for health-provider code and `platform/` for platform seams.
- Screens belong under `ui/screen/`; reusable UI belongs under `ui/component/`; theme and dimensions belong under `ui/theme/`.
- Models should stay in `model/`. UseCases should stay in `domain/usecase/`, Actions in `domain/action/`, and ViewModels in `viewmodel/`.
- Avoid flat root-package growth. New root-package files should be limited to app entry points or intentionally shared package-level APIs.

## UseCases And Actions

- Reads should be modeled as UseCases when they are reused, asynchronous, cross-layer, or contain business logic.
- Writes and side-effecting operations should be modeled as Actions when they coordinate multiple calls or need consistent error/timestamp behavior.
- UseCases and Actions should expose small call surfaces, typically `operator fun invoke(...)`.
- Keep timestamp and timezone conversion in the layer closest to the data boundary, not scattered through UI.

## Compose UI

- Composables should be deterministic functions of state plus callbacks.
- User-visible strings should come from Compose resources via `stringResource()` in UI code.
- Shared spacing, sizes, and radii should come from the app theme dimensions in `ui/theme/`; keep inline `dp` only for trivial 0-2dp details or one-off drawing math.
- Keep transient UI selection and gesture state local when it is view-only.
- Hoist state when another screen, ViewModel, platform callback, or navigation route must observe or restore it.
- Keep expensive display projections, grouped rows, filtered lists, and chart data preparation outside frequently recomposing UI where practical.
- Use stable dimensions and responsive constraints for fixed-format UI such as charts, grids, toolbars, bottom navigation, cards, and metric tiles.

## Navigation And Platform Behavior

- Keep navigation transitions explicit and reversible.
- Secondary screens should support toolbar back and Android system back consistently.
- If the app uses local navigation state instead of a navigation library, maintain a small back stack rather than relying on process/activity exit behavior.
- Platform-specific back handling should delegate to common navigation state when possible.

## Testing And Verification

- Add focused tests for domain or projection logic when behavior is non-trivial.
- Compile every touched source set when changing common or platform code.
- UI changes should be verified by tracing the named user flows and screen paths, not just by compiling.
