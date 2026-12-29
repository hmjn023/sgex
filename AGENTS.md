# Repository Guidelines

SGEX is a Silent Gear add-on for Minecraft 1.21.1 on NeoForge. Use JDK 21 and the checked-in Gradle 8.8 wrapper.

## Project Structure

- Java sources live in `src/main/java/hmjn023/sgex/`. `SGEX.java` is the mod entry point. Core and trait logic lives in `core/` and `trait/`, optional integrations in `module/compat/<modid>/`, and rendering and screens in `client/`.
- `src/main/resources/assets/sgex/` contains models, textures, shaders, and translations. `src/main/resources/data/sgex/` contains recipes, tags, loot tables, Silent Gear materials and traits, and GameTest structures.
- GameTests live in the main Java source tree, primarily in `gametest/`. Design notes live in `docs/sgear_migration/`.

## Build, Test, and Development

- `./gradlew compileJava` checks Java compilation.
- `./gradlew build` packages the mod JAR in `build/libs/`.
- `./gradlew runClient` launches the development client. `./gradlew runServer` starts the headless development server.
- `./gradlew runGameTestServer` runs the NeoForge GameTest suite for the `sgex` namespace.

## Coding Style

Follow `.editorconfig`. Use UTF-8 and LF line endings. In Java, use four-space indentation, eight spaces for continuations, and a 120-character line limit. Use `UpperCamelCase` for classes, `lowerCamelCase` for methods, and `lower_snake_case` for registry IDs and resource paths. Update both `en_us.json` and `ja_jp.json` when adding user-facing text. Keep optional-mod API calls behind the existing compatibility module boundaries.

## Testing Guidelines

Use descriptive `lowerCamelCase` methods annotated with `@GameTest` in `*GameTests` classes. Start with the default suite. For compatibility changes, rerun with the target mod loaded, for example with `-PwithCompatRuntime=true` for Mekanism. See `README.md` for additional profiles and confirm the mod appears in the server log, since some checks skip when it is absent.

## Commits and Pull Requests

Follow the history’s short, change-focused commit subjects, commonly written in Japanese, such as `共通タグ(c)とブロックルートテーブルを追加`. In pull requests, summarize the gameplay or compatibility impact, link related issues when available, and list the commands and mod profiles used for verification. Include screenshots for visible changes.
