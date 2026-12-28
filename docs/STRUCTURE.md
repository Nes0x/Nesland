# Project Directory & Package Structure

The Gradle root includes :app and :stub. The sibling ../nesland-island-kit is an included composite build with island-sdk, island-sdk-compose, island-cards-core, island-cards-ui and island-tasker-plugin. The app namespace and application ID are pl.nes0x.nesland.

## Application source

| Path under app/src/main/java | Responsibility |
| --- | --- |
| com/sameerasw/essentials/ | Existing engine and application components; legacy internal namespace, not the public package ID |
| com/sameerasw/essentials/data/repository/ | Preferences and repositories |
| com/sameerasw/essentials/domain/ | Models, settings/search/permission registries and controllers |
| com/sameerasw/essentials/island/ | Plugins, display policy, gesture runtime, state, services and overlay UI |
| com/sameerasw/essentials/external/ | General external control API |
| com/sameerasw/essentials/ui/ | Shared components, settings screens, activity routes and navigation |
| com/sameerasw/essentials/viewmodels/ | Reactive state for app settings and device features |
| pl/nes0x/nesland/ui/ | Nesland shell, dock, design tokens and search |
| pl/nes0x/nesland/ui/onboarding/ | First-run landing, interactive tutorial, migration review and replay |
| pl/nes0x/nesland/migration/ | Bounded Essentials export parsing, compatible settings validation and coexistence checks |
| pl/nes0x/nesland/integration/ | Builder, config store, integration API, automation, Tasker editors, diagnostics, real surface preview and host adapter |
| pl/nes0x/nesland/haptics/ | Shared settings-aware Island haptic routing |

Resources are under app/src/main/res/values (English) and values-pl (Polish). Local unit tests are in app/src/test; instrumentation tests are in app/src/androidTest. See [Development guide](DEVELOPMENT_GUIDE.md) for phase-end checks.
