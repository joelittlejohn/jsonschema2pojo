# AGENTS.md

Guidance for AI coding agents working in this repository. To use jsonschema2pojo in another project, read <https://www.jsonschema2pojo.org/llms.txt> instead.

## Build and test

- Use JDK 17; it is what CI runs.
- Full build, including integration tests: `./mvnw clean verify`
- Integration tests live in `jsonschema2pojo-integration-tests` and run under Failsafe, so `./mvnw test` does not run them.
- One integration test: `./mvnw verify -pl jsonschema2pojo-integration-tests -am -Dit.test=RequiredIT`. The `-am` builds core and the Maven plugin in the same run, so the test never sees a stale or missing snapshot.
- CI also builds the Android example in `jsonschema2pojo-gradle-plugin/example/android`. It needs the Android SDK, so a change to the shape of generated types can fail there after passing locally.

## Layout

- `jsonschema2pojo-core`: the generator
- `jsonschema2pojo-maven-plugin`, `jsonschema2pojo-gradle-plugin`, `jsonschema2pojo-cli`: front ends over the same `GenerationConfig`
- `jsonschema2pojo-integration-tests`: schemas in, generated and compiled Java out

## How generation works

Rules are applied in a chain: `SchemaRule` → `TypeRule` → `ObjectRule` → `PropertiesRule` → `PropertyRule`. Each implements `Rule<T, R>`. `RuleFactory` creates them all and is the extension point for custom behaviour. Annotators (`Jackson2Annotator`, `GsonAnnotator`, ...) add the library-specific annotations.

## Adding or changing a configuration option

Every option must be added in all of these, or one front end silently lacks it:

1. `GenerationConfig` (with Javadoc) and `DefaultGenerationConfig` in core
2. `Jsonschema2PojoMojo` in the Maven plugin
3. `Arguments` in the CLI
4. `JsonSchemaExtension.groovy` in the Gradle plugin
5. `jsonschema2pojo-gradle-plugin/README.md`

## Rules for changes

- A change to code generation needs an integration test: an example schema plus assertions on the generated type. Pull requests without one are not merged.
- Java source files carry a licence header taken from `NOTICE`. The build adds it for you (`license:format` runs in `process-sources`), so build before committing a new file and include the header change in your commit.
- Formatter settings are in `jsonschema2pojo-eclipse-formatter.xml` and `jsonschema2pojo-intellij-formatter.xml`.
- Do not edit version numbers in `README.md` or the Gradle README; the release script rewrites them.
- Keep commits logical and squash fix-ups. See `CONTRIBUTING.md`.

## Where the docs live

- `README.md`: overview and minimal examples
- GitHub wiki (separate repository, `jsonschema2pojo.wiki.git`): Getting Started and the keyword Reference. A change to how a keyword is handled needs a Reference update there.
- `jsonschema2pojo-gradle-plugin/README.md`: Gradle usage
- `gh-pages` branch: the jsonschema2pojo.org web app, plus `site/` and `javadocs/` which are generated at release time and must not be edited by hand
- `resources/public/llms.txt` on the `gh-pages` branch, served at <https://www.jsonschema2pojo.org/llms.txt>: an index of the above for AI tools; update it when a doc moves
