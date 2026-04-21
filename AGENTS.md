# Repository Guidelines

## Project Structure & Module Organization
This repository is a simple IntelliJ Java project. Source files live in `src/`, and the IDE is configured to compile output into `out/`. Keep production code under `src/` using clear package boundaries, and group socket, thread, and shared model classes by responsibility instead of mixing everything in one file.

Example layout:
`src/.../server/`
`src/.../client/`
`src/.../shared/`

IDE metadata lives in `.idea/` and `Ejercicio Sockets e hilos.iml`. Do not treat those files as the source of truth for application logic.

## Build, Test, and Development Commands
No Gradle or Maven wrapper is committed in this snapshot, so local work is expected to run through IntelliJ or plain `javac`.

- `javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName`
  Compiles all Java sources into `out/`.
- `java -cp out fully.qualified.MainClass`
  Runs the compiled entry point from the output directory.
- IntelliJ: `Build > Build Project`
  Preferred option when package structure or run configurations are still changing.

## Coding Style & Naming Conventions
Use 4-space indentation and keep files ASCII unless the codebase already requires otherwise. Follow standard Java naming:

- Classes: `PascalCase`
- Methods and variables: `camelCase`
- Constants: `UPPER_SNAKE_CASE`
- Packages: lowercase

Prefer one public class per file. Keep thread coordination explicit, name sockets and ports clearly, and avoid hidden shared mutable state.

## Testing Guidelines
There is no committed test framework yet. When adding tests, mirror the source package structure under `test/` or `src/test/java/` and use descriptive names such as `ChatServerTest` or `ClientConnectionIntegrationTest`. Prioritize coverage for connection setup, message exchange, disconnect handling, and thread synchronization edge cases.

## Commit & Pull Request Guidelines
No local Git history is available in this folder, so there is no repository-specific commit convention to copy. Use short imperative commit messages such as `Add threaded client handler` or `Fix socket close on disconnect`.

Pull requests should include:

- A short summary of behavior changes
- The manual test steps used
- Screenshots or console logs only when they clarify runtime behavior

## Agent-Specific Instructions
Remember this project uses Java in a plain IntelliJ module setup. Ask for permission before major refactors, package reorganizations, or architecture changes.
