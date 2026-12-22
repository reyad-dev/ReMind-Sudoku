# Technical architecture
Native Kotlin + Jetpack Compose Material 3; single Activity, Navigation Compose stable supported release; ViewModel + immutable StateFlow and unidirectional flow. Room for structured state, DataStore for settings, Hilt for DI (or documented simpler manual DI if compatible issues; do not mix patterns). Coroutines/Flow, serialization for versioned engine state, Gradle Kotlin DSL version catalog, unit and instrumentation tests. No backend/API or cloud sync.

## Target repository (create incrementally, not empty module explosion)
```text
app/                       # composition root, MainActivity, DI, nav
core/model/                # pure common IDs, session metadata, capabilities
core/game-api/             # pure typed engine contracts, registry interfaces
core/designsystem/         # Compose theme, components, vector icons
core/database/             # Room entities, DAO, migrations
core/data/                 # repo implementations, serialization, export
core/testing/              # fixtures, fake clock/RNG, test utilities
engine/sudoku/             # pure Kotlin: constraints, solver, generator, hints
engine/mindgames/          # pure subpackages; split if justified
engine/training/           # pure local scoring/plan algorithms
feature/home/              # home and library
feature/sudoku/            # gameplay ViewModel, renderer, academy
feature/mindgames/         # typed renderers and controllers
feature/training/          # baseline, daily workout
feature/progress/          # reports and history
feature/settings/          # preferences, import/export
build-logic/               # convention plugins only when duplication warrants
```
M0 create app + model/game-api + sudoku + design-system, add DB/data/feature modules when needed. Each Gradle path documented in actual settings; if changing name, update commands and docs. Pure engines Kotlin/JVM only. `core/testing` used in test scopes only.

## Dependency rules (arrow means depends on)
```mermaid
graph TD
 A[app] --> F[features]
 F --> DS[designsystem]
 F --> API[game-api/model]
 F --> R[repository interfaces in model]
 A --> D[data implementation]
 D --> DB[database]
 D --> API
 A --> E[engines]
 E --> API
 D --> E
```
Repository interfaces live in pure model (split into core/domain if later justified). Sudoku feature may depend on typed sudoku public API; no feature-to-feature dependency; no engine references to UI, storage, Android Context or resources. Database knows no feature or engine algorithm. Cross-game dispatch through registry; no central giant `when` in UI. App binds implementations, owns nav routes and feature flags. Avoid circular dependencies.

## State flow and persistence
UI Intent → ViewModel sequential reducer (single writer) → engine validates action → repo transaction stores snapshot and move diff → update authoritative StateFlow → Compose. Selection-only UI state can be transient; settings snapshot on session create. Keep previous committed state if write fails and show retry. DB is source of truth for durable session; optimistic visuals only if clearly pending and reconciled. Generator on bounded Dispatchers.Default, IO on injected dispatcher; cancellation on leaving and time budget. Use structured scopes, no GlobalScope. Background/foreground events serialized with actions. Restore by session ID from SavedStateHandle + database; never store full puzzle in nav arguments.

## Generic extension contract
Each GameDefinition registers GameId, supported modes/difficulties, settings schema, renderer factory in feature layer, engine codec version and training metadata. Pure `GameEngine<P,S,A>` typed contract in 17. Persist versioned payload per game; validate on decode. No unchecked casts beyond isolated registry bridge with type/version checks. New game needs generator/curated bank, validator, session reducer, hints or explicit unsupported flag, state codec, accessibility and tests.

## Toolchain policy
Use stable AGP/Gradle/Kotlin/KSP/Compose/Room/Hilt combinations from official release notes. Do not blindly use latest versions or force legacy plugin patterns on AGP 9+. Pin via catalog/wrapper, commit generated wrapper, document exact compatibility/JDK in ADR. Dependency verification and license audit before release. No version ranges, alpha by default or unknown repositories.
