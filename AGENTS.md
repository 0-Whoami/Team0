# AGENTS.md — QueueCare (Team-0 OPD Queue & Token Board)

> **Read this file before writing any code.** Every developer and AI coding agent working on `https://github.com/0-Whoami/Team0` must follow these conventions, contracts, and file ownership rules so parallel work merges cleanly without conflicts.

---

## 1. Project Identity & Stack

- **Problem:** `#6 OPD Queue & Token Board` — Govt hospital OPDs have chaotic queues with no wait visibility.
- **Users:** Patients, attendants, reception staff, waiting-hall TV screen.
- **Package Root:** `com.team0.queuecare`
- **Tech Stack:** Kotlin Multiplatform targeting **WebAssembly (`wasmJs`)** with **Compose Multiplatform (Material 3)**, built using the **Kotlin Toolchain (`kotlin` / `kotlin.bat`)**.
- **Target Deployment:** Static Wasm bundle deployed to **GitHub Pages** (`https://0-whoami.github.io/Team0/`) via GitHub Actions.

### Essential Commands

Run from repo root (`QueueCare/`):
- **Build everything:** `./kotlin build` (Windows: `.\kotlin.bat build`)
- **Run web app locally:** `./kotlin run -m webApp` (Windows: `.\kotlin.bat run -m webApp`)
- **Run unit tests:** `./kotlin test` (Windows: `.\kotlin.bat test`)

---

## 2. Architecture & File Ownership (Anti-Conflict Rules)

To allow up to 4 people + AI agents to work in parallel, the codebase is split into **Frozen Core Contracts** (built in Phase 0) and **Isolated Feature Tracks** (built in Phase 1).

```text
shared/
├── src/
│   ├── App.kt                         # [PHASE 0 / LEAD] Root shell + hash router + role switcher
│   ├── domain/                        # [FROZEN AFTER PHASE 0] Pure Kotlin models, state machine, ETA math
│   │   ├── Models.kt                  # Department, Token, Priority, TokenStatus, QueueSnapshot
│   │   ├── QueueEngine.kt             # Pure reducer: issue, callNext, skip, recall, done, requeue, setup
│   │   └── EtaCalculator.kt           # Priority ordering + avg consult-time ETA computation
│   ├── platform/                      # [FROZEN AFTER PHASE 0] expect declarations (NO wasmJs code here)
│   │   ├── BrowserBridge.kt           # BroadcastChannel, LocalStorage, UrlHashRouter, SpeechSynthesizer, Fullscreen
│   │   └── TimeProvider.kt            # Epoch millis & formatting helpers
│   ├── state/                         # [FROZEN AFTER PHASE 0] Single source of truth
│   │   ├── QueueStore.kt              # StateFlow<QueueSnapshot>, dispatch(Action), BroadcastChannel sync
│   │   ├── SeedData.kt                # Realistic govt hospital OPD presets (Medicine, Pediatrics, Ortho, ENT, Cardio)
│   │   └── LiveSimulator.kt           # Toggleable simulated arrivals & consult completions
│   ├── theme/                         # [FROZEN AFTER PHASE 0] Design tokens & themes
│   │   ├── QueueCareTheme.kt          # Calm Medical Blues, High-Contrast Board, Dark Board themes
│   │   └── StatusColors.kt            # Canonical status & priority colors + typography helpers
│   └── ui/
│       ├── components/                # [SHARED] Reusable badges, confirmation dialogs, responsive helpers
│       ├── patient/                   # [TRACK A OWNER] Mobile-first Patient View
│       ├── staff/                     # [TRACK B OWNER] Desktop-first Staff Console + shortcuts
│       ├── board/                     # [TRACK C OWNER] 16:9 TV Waiting-Hall Display Board + TTS + auto-scroll
│       └── setup/                     # [TRACK D OWNER] Department Setup + Simulation controls
└── src@wasmJs/
    └── platform/
        └── BrowserBridge.wasmJs.kt    # [PHASE 0 / TRACK D] actual JS-interop implementations
```

### Strict Rules for AI Agents

1. **DO NOT modify frozen contracts (`domain/`, `state/`, `theme/`, `platform/`)** during Phase 1 feature work unless agreed by the team lead. If you need a new field or action, document it and coordinate via the Phase 0 owner.
2. **ONLY edit files inside your assigned Track folder** (`ui/patient/`, `ui/staff/`, `ui/board/`, or `ui/setup/`) plus dedicated unit tests in `shared/test/`.
3. **Never write raw `js(...)` or `org.w3c.*` calls inside `shared/src/`**. All browser APIs (`BroadcastChannel`, `localStorage`, `window.speechSynthesis`, `window.location.hash`, `document.documentElement.requestFullscreen`) live behind `expect`/`actual` in `shared/src/platform/` and `shared/src@wasmJs/platform/`.
4. **Kotlin/Wasm (`wasmJs`) Interop Rules:**
   - Do not pass Kotlin lambdas with non-primitive parameters directly into `js(...)` blocks without `JsAny` / primitive wrappers.
   - Prefer `String`, `Int`, `Double`, `Boolean` across `js(...)` boundaries.
   - Always guard browser APIs like `window.speechSynthesis` and `BroadcastChannel` with try/catch or feature detection (`typeof BroadcastChannel !== 'undefined'`) so tests and restricted browsers never crash.
5. **Routing Rules (GitHub Pages Compatibility):**
   - Always use **hash routing** (`#/patient`, `#/staff`, `#/board`, `#/setup`), NEVER root-relative history paths (`/board`), because GitHub Pages hosts at `/Team0/`.
   - Opening a view in a new tab (`window.open("#/board", "_blank")`) must automatically connect to the same `BroadcastChannel("queuecare_opd_sync_v1")` and hydrate from `localStorage`.
6. **UI & Accessibility Rules:**
   - Every destructive action (`Skip Token`, `Clear Department Queue`, `Reset Demo Data`, `Delete Department`) MUST show a confirmation dialog.
   - Use canonical status colors from `StatusColors.kt` — never hardcode random status hex values in individual screens.
   - Do not leave blocking dialogs, `TODO()` throws, or placeholder screens that crash compilation.

---

## 3. Canonical Domain & Sync Contract

### Token Lifecycle State Machine

```text
WAITING ──(Call Next)──▶ CALLED ──(Mark Done)──▶ DONE
   ▲                       │
   │                  (Skip / No-Show)
   │                       ▼
   └───(Re-Queue)────── SKIPPED
                           │
                      (Recall) ──▶ CALLED (flashes alert + re-announces TTS)
```

### Priority Ordering Rule

Inside each department's waiting queue, tokens are ordered by:
1. `Priority.EMERGENCY` (rank 0)
2. `Priority.ELDERLY` (rank 1)
3. `Priority.NORMAL` (rank 2)
4. Tie-breaker: `createdAtEpochMs` ascending (FIFO within the same priority tier).

### Multi-Tab Sync Protocol (`BroadcastChannel`)

- Channel name: `"queuecare_opd_sync_v1"`
- Persistence key (`localStorage`): `"queuecare_opd_snapshot_v1"`
- Every state mutation in `QueueStore.dispatch(action)`:
  1. Runs pure `QueueEngine.reduce(currentSnapshot, action, nowMs)`.
  2. Recomputes positions and ETAs for all waiting tokens via `EtaCalculator`.
  3. Updates `StateFlow<QueueSnapshot>`.
  4. Persists serialized snapshot + `version` + `senderTabId` to `localStorage`.
  5. Posts message to `BroadcastChannel`.
- Receiving tabs ignore messages with matching `senderTabId`, validate `version >= localVersion` (or newer `updatedAtEpochMs`), update their `StateFlow`, and trigger local UI/TTS effects (e.g., Display Board flashes + speaks newly `CALLED` or `RECALLED` tokens).

---

## 4. Git Workflow & Definition of Done

1. **Branch naming:**
   - `phase0/foundation`
   - `feat/track-a-patient`
   - `feat/track-b-staff`
   - `feat/track-c-board`
   - `feat/track-d-setup-sync`
2. **Before opening a PR / merging to `main`:**
   - `./kotlin build` passes with 0 errors.
   - `./kotlin test` passes all unit tests.
   - Verified locally in browser (`./kotlin run -m webApp`) across 2+ tabs simultaneously.
   - Checked responsive layout for the screen's target viewport (Mobile 390px / Desktop 1280px / TV 1920x1080).
