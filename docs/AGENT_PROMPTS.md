# Copy-Paste Prompts for Team-0 AI Agents

Give each teammate one prompt below. Every agent **must** read `AGENTS.md` and `PLAN.md` first so they respect frozen contracts and folder boundaries.

---

## Phase 0 Prompt (Lead Developer Only — Run First)

> Read `AGENTS.md` and `PLAN.md` in full. We are building **QueueCare** (`com.team0.queuecare`) in Kotlin Multiplatform (`wasmJs`) + Compose Multiplatform.
>
> Execute **Phase 0**:
> 1. Create the frozen domain layer in `shared/src/domain/`: `Models.kt`, `EtaCalculator.kt`, and `QueueEngine.kt` (supporting issue, priority sorting `EMERGENCY > ELDERLY > NORMAL`, callNext, skip, recall, done, requeue, department CRUD, and dynamic ETA recomputation on every action).
> 2. Create `shared/src/platform/BrowserBridge.kt` (`expect` interfaces for `BroadcastChannel`, `LocalStorage`, `SpeechSynthesizer`, `UrlHashRouter`, `FullscreenController`, and `TimeProvider`) and implement them in `shared/src@wasmJs/platform/BrowserBridge.wasmJs.kt` using safe `wasmJs` JS interop.
> 3. Create `shared/src/state/QueueStore.kt`, `SeedData.kt`, and `LiveSimulator.kt`.
> 4. Create `shared/src/theme/QueueCareTheme.kt` and `StatusColors.kt` supporting 3 themes: `CALM_MEDICAL`, `HIGH_CONTRAST`, and `DARK_BOARD`.
> 5. Update `shared/src/App.kt` with hash-based routing (`#/patient`, `#/staff`, `#/board`, `#/setup`), placeholder screen stubs in `ui/patient/`, `ui/staff/`, `ui/board/`, `ui/setup/`, a responsive navigation bar, and an "Open Display Board in New Tab" button.
> 6. Add comprehensive unit tests in `shared/test/` for `QueueEngine` and `EtaCalculator`.
> 7. Create `.github/workflows/deploy.yml` to build the `webApp` Wasm bundle with `./kotlin build` and deploy to GitHub Pages.
> 8. Run `./kotlin test` and `./kotlin build` and verify both pass before finishing.

---

## Track A Prompt — Patient View (Mobile-First)

> Read `AGENTS.md` and `PLAN.md` first. Do NOT modify files in `domain/`, `state/`, `platform/`, `theme/`, or other `ui/` tracks.
>
> You own `shared/src/ui/patient/`. Build the **Patient & Attendant View** (`PatientScreen.kt` + subcomponents):
> 1. Mobile-first responsive layout (`maxWidth = 520.dp` centered on larger viewports).
> 2. **Get Token Form:** Department selector cards showing live waiting count & avg consult time, Priority selector (`NORMAL`, `ELDERLY`, `EMERGENCY`), optional patient name/note field, and a primary `"Get Token"` button dispatching to `QueueStore`.
> 3. **Active Token Tracker:** Persist the active `myTokenId` via `BrowserBridge` local storage so refreshing the tab keeps tracking. Show oversized token code, canonical status badge (`StatusColors`), live `#position` and `~ETA` mins, and a 4-step progress indicator (`Token → Track → Called → Done`).
> 4. **Edge States:** When `CALLED`, show an urgent attention card with counter/room directions. When `SKIPPED`, show a clear notice with a **"Re-Queue Token"** button that dispatches `RequeueToken`. Also allow tracking/switching to another token by code.
> 5. Verify `./kotlin build` and `./kotlin test` pass.

---

## Track B Prompt — Staff Console (Desktop-First)

> Read `AGENTS.md` and `PLAN.md` first. Do NOT modify files in `domain/`, `state/`, `platform/`, `theme/`, or other `ui/` tracks.
>
> You own `shared/src/ui/staff/`. Build the **Reception & Doctor Staff Console** (`StaffScreen.kt` + subcomponents):
> 1. Desktop-first split layout: Left department selector rail (live waiting count, currently called token per dept) + main console workspace.
> 2. **Now Serving Card:** Shows currently `CALLED` token (huge code, priority badge, elapsed consult time) with prominent actions: **Done (`D`)**, **Recall (`R`)**, **Skip (`S`)**, and **Call Next (`N`)**.
> 3. **Queue Lists:** Tabs or side-by-side panels for **Waiting Queue** (showing priority order + ETA) and **Skipped Tokens** (with one-click **Re-Queue** button). Include a quick `"Issue Walk-in / Emergency Token"` modal or bar.
> 4. **Confirmation Dialogs:** Skipping a token or clearing a department queue MUST require user confirmation via an `AlertDialog`.
> 5. **Keyboard Shortcuts:** Wire Compose `onPreviewKeyEvent` / key handlers for `N` (Call Next), `D` (Done), `R` (Recall), `S` (Skip with confirm), `1–9` (select department), and `?` (toggle shortcut legend dialog). Guard against firing when a text input is focused.
> 6. Verify `./kotlin build` and `./kotlin test` pass.

---

## Track C Prompt — Waiting-Hall Display Board (TV 16:9 + TTS)

> Read `AGENTS.md` and `PLAN.md` first. Do NOT modify files in `domain/`, `state/`, `platform/`, `theme/`, or other `ui/` tracks.
>
> You own `shared/src/ui/board/`. Build the **Waiting-Hall TV Display Board** (`DisplayBoardScreen.kt` + subcomponents):
> 1. **16:9 / 10-ft Readability Layout:** Clean header (`QueueCare Govt. OPD`, live clock, Theme switcher for `Calm Medical` / `High-Contrast` / `Dark Board`, TTS Mute/Unmute + `"Click to Enable Audio"` pill, Fullscreen toggle).
> 2. **Now Serving Section:** Large high-contrast cards (`48sp–96sp` bold tabular numerals) displaying currently `CALLED` tokens across departments with counter/room name and priority badge.
> 3. **Flashing Call Alert:** Observe `snapshot.latestAnnouncement`; whenever `eventId` changes, trigger a 5-second animated flashing/pulsing alert banner and border highlight on the called/recalled token.
> 4. **Auto-Scrolling Upcoming Queue:** Display upcoming `WAITING` tokens with department, priority badge, and ETA. Implement smooth auto-scrolling via `LazyListState` + `LaunchedEffect` when content overflows.
> 5. **Web Speech API TTS:** When `latestAnnouncement` changes and TTS is enabled, call `BrowserBridge.speechSynthesizer.speak(...)` with clear spacing (e.g., `"Token M E D 0 1 4, please proceed to General Medicine, Room 102"`).
> 6. Verify `./kotlin build` and `./kotlin test` pass.

---

## Track D Prompt — Department Setup, Simulator & Deployment QA

> Read `AGENTS.md` and `PLAN.md` first. Do NOT modify `domain/` or `theme/` contracts without coordinating with the team.
>
> You own `shared/src/ui/setup/` and final deployment/sync QA:
> 1. Build `SetupScreen.kt`:
>    - List all departments with active/paused toggle, counter/room edit, and **Avg Consult Time** slider/stepper (`2–30 min`). Editing immediately dispatches to `QueueStore` so ETAs recompute across all open tabs.
>    - Add New Department form (Name, 2–4 letter Prefix, Counter/Room, Avg Consult Minutes).
>    - Delete Department & Reset Queue / Reset All Demo Data buttons — all guarded by **Confirmation Dialogs**.
> 2. **Simulation & Demo Controls Card:**
>    - Toggle `Live Simulation` (`ON/OFF`) + speed selector (`Normal` / `Fast 3x`).
>    - `"Seed Busy OPD Crowd"` button to populate realistic mixed-priority tokens.
> 3. **Sync & GitHub Pages Audit:**
>    - Verify `BroadcastChannel` + `localStorage` hydration works cleanly across 3 tabs (`#/patient`, `#/staff`, `#/board`).
>    - Verify `.github/workflows/deploy.yml` produces a working static bundle under GitHub Pages subpath `/Team0/`.
> 4. Verify `./kotlin build` and `./kotlin test` pass.
