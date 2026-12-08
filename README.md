# Pocket Codex AI

Android-first assistant with a Codex-inspired dark UI and a classic conversational interface.

## Current prototype

- Native Android Java app (min Android 8 / API 26).
- Classic chat-style prompt and answer flow using OpenAI-compatible `chat/completions` endpoints.
- Configurable API base URL, model, and API key.
- SAF folder picker for granting access to a project directory.
- Debug APK is built by GitHub Actions on pushes to `main` and manually via workflow dispatch.

> Provider API usage can still have billing, rate limits, or account quotas. “Classic chat” means a regular message/response interface, not unlimited provider usage. ChatGPT account login is not the same as API access, and an API key must be obtained through the provider's official account dashboard.

## Planned development

1. **Service connections** — add official OAuth flows where each provider supports them (GitHub first). No password collection or fake login pages. Provider client IDs and callback configuration must be supplied through legitimate app registration.
2. **Project workspace** — index user-selected project files via Android's Storage Access Framework, show file tree and diffs, and require confirmation before applying edits.
3. **PC companion** — optional desktop agent for Windows/Linux/macOS, paired with the Android app using a one-time QR code and authenticated encrypted connection. It should be opt-in, visible while connected, and ask before running commands or modifying files. Do not expose a public unauthenticated remote-control port.
4. **Classic chat polish** — conversation history, model/provider picker, response streaming, and session management.
5. **Build validation** — produce and test debug APK artifacts in Actions before describing them as ready.

## Build

GitHub Actions workflow: `.github/workflows/build.yml`.
Download the artifact named `pocket-codex-debug-apk` from a successful Actions run.
