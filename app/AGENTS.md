# AGENTS.md (app/ and core/ Android rules)

Loaded when you work on Android code. The root AGENTS.md still applies.

- Package root: com.equilux.app. Feature code in feature/<name>/ with Screen, ViewModel, UiState, Event files.
- Every screen composable takes state and callbacks. Previews use fake state. Add `Modifier.testTag("screen_element")` to every interactive or asserted element.
- Colors, shapes, spacing and motion come from core:design tokens only. No hardcoded hex values or dp magic numbers in feature code.
- Use the surface components (EqCard, EqBottomSheet, GlassBottomBar). Do not call the backdrop library from feature code.
- Animated values are read in draw or layout lambdas. Check `scripts/jank-report.sh` after adding animation.
- Strings in res/values/strings.xml. Content descriptions for icons and charts.
- Manifest changes must keep the exported flags and permission list from docs/security.md section 5.
- Never call Room, Ktor or Health Connect from a Composable or ViewModel directly. Go through repositories and use cases.
- Run `./gradlew detekt ktlintCheck testDebugUnitTest` before every commit.
- Never use the at-sign path syntax inside AGENTS.md files.
- Make test tags visible to scripts/ui-dump.sh: set `Modifier.semantics { testTagsAsResourceId = true }` once on the root composable (debug builds only), then every testTag shows up as a resource-id.
