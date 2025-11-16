# Repository Guidelines

## Project Structure & Module Organization
Superb Warfare targets Forge 1.20.1 on Java 17. Core gameplay logic lives in `src/main/java/com/atsuishio/superbwarfare` and is split by feature: `init` for registries, `client` for HUD and input, `compat` for optional mods, and `network` for packets. Game data sits in `src/main/resources/assets/superbwarfare`, while `META-INF/mods.toml`, `accesstransformer.cfg`, and mixin descriptors sit beside it. Datagen artifacts land in `src/generated/resources`; never hand-edit them, just rerun the generator.

## Build, Test, and Development Commands
Use `./gradlew clean build` to create a reobfuscated jar under `build/libs`. `./gradlew runClient` boots a dev client inside `run/` with GameTests enabled, and `./gradlew runServer` validates dedicated logic. Refresh recipes, loot, and tags with `./gradlew runData`, then commit the generated resources. IDE sync tasks (`idea`, `eclipse`) only need rerunning after Gradle or Forge upgrades.

## Coding Style & Naming Conventions
Follow 4-space indentation, same-line braces, and avoid wildcard imports except inside registry aggregators. Keep packages under `com.atsuishio.superbwarfare.<subsystem>` (for example `client.overlay` or `item.gun`). Registry holders follow the `ModX` naming pattern with a `DeferredRegister` field named `REGISTRY`. Asset file names, translation keys, and identifiers stay lower_snake_case, such as `assets/superbwarfare/models/item/mk23.json`. Reuse utilities like `ModUtils.loc` for `ResourceLocation`s and `ModUtils.addNetworkMessage` for packet plumbing.

## Testing Guidelines
Forge GameTests already target the `superbwarfare` namespace; author suites under a `gametest` package and run them with `./gradlew runGameTestServer` before pushing. Smoke-test new rendering or HUD changes in `runClient` (logging markers `REGISTRIES` are preconfigured). Gameplay or balance tweaks should include brief manual notes plus screenshots or clips for UI-visible changes.

## Commit & Pull Request Guidelines
Recent upstream commits are short, present-tense Mandarin summaries that often bundle multiple edits with commas (example: `修复卸弹死循环问题，调整火炮弹药提供者写法`). Keep that style: state the headline change in ≤60 Chinese characters and skip prefixes like `feat:`. Pull requests should describe scope, list the Gradle commands you ran, mention whether datagen outputs changed, link issues, and attach media for texture or model updates. Flag any mixin, capability, or packet edits so reviewers can focus on regression risk.

## Configuration & Security Notes
`ClientConfig`, `CommonConfig`, and `ServerConfig` (registered in `ModUtils`) own user-facing toggles—document migrations whenever you touch them. Keep dependency versions in `gradle.properties` current and never commit credentials; the build only uses public Maven endpoints.
