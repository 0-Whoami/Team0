# QueueCare — OPD Queue & Token Board

> **Clear, live hospital OPD queues for everyone** — built so patients always know their turn and wait time, hospital staff can manage counters effortlessly, and waiting-hall TVs announce every call aloud.

**Live Web App:** [`https://0-whoami.github.io/Team0/`](https://0-whoami.github.io/Team0/)  
**Repository:** [`https://github.com/0-Whoami/Team0`](https://github.com/0-Whoami/Team0)

---

## Table of Contents

1. [What Is QueueCare? (For Everyday Users)](#1-what-is-queuecare-for-everyday-users)
2. [How to Use Each Screen (Step-by-Step Guide)](#2-how-to-use-each-screen-step-by-step-guide)
3. [How the Queue & System Flows Work](#3-how-the-queue--system-flows-work)
4. [Inside the Program (Technical Architecture)](#4-inside-the-program-technical-architecture)
5. [Project Structure](#5-project-structure)
6. [Build, Run, Test & Deploy](#6-build-run-test--deploy)

---

## 1. What Is QueueCare? (For Everyday Users)

### The Problem It Solves
In busy outpatient departments (OPDs) at hospitals and clinics, waiting halls often feel chaotic:
- Patients wait for hours without knowing **how many people are ahead of them** or **how many minutes are left**.
- People miss their turn because they step outside or cannot hear a staff member calling a name.
- Elderly or emergency patients need faster care without causing confusion in the regular line.
- Small clinics and public OPDs often do not have expensive server hardware or dedicated IT networks just to run a token screen.

### How QueueCare Helps
QueueCare turns any standard web browser (phone, desktop, or waiting-hall TV) into a **live OPD queue system** — with **no backend server, no login, and no installation required**.

| Who uses it? | What they get |
| :--- | :--- |
| **Patients & Attendants** | Take a digital OPD token on a phone, see live queue position (`#3 in queue`) and estimated wait time (`~14 mins`), get voice call alerts, and re-join the line with one tap if skipped. Available in **English, বাংলা (Bengali), and हिन्दी (Hindi)**. |
| **Reception & OPD Staff** | Manage each department's counter from a clean desktop console — call the next patient, mark consultations done, skip no-shows (with safety confirmation), recall patients, or issue walk-in/emergency tokens using buttons or single-key shortcuts. |
| **Waiting-Hall TV Display** | A large, high-contrast 16:9 board readable from across the room (`10+ ft`). Flashes an alert banner and speaks announcements aloud (`"Token M E D 0 0 2, please proceed to General Medicine, Room 101"`) whenever a patient is called. |
| **Hospital / Demo Admins** | Add or edit departments, change consultation times, switch board themes, seed a realistic crowd, or turn on the live simulator to preview busy hospital traffic. |

> **Try it in 30 seconds on one computer:**  
> Open the app, click **Open Display Board** and **Open Patient View** from the top bar so you have multiple tabs side-by-side. Whenever staff press **Call Next** in one tab, the Patient tab and Display Board tab update **instantly**!

---

## 2. How to Use Each Screen (Step-by-Step Guide)

QueueCare has **4 connected screens**, accessible from the top navigation bar or via direct URL hash links:

### A. Patient View (`#/patient`) — *Designed for Phones*
1. **Choose your language:** Switch anytime between **EN**, **বাং (Bengali)**, and **हिं (Hindi)** at the top right.
2. **Pick a department:** Tap an OPD clinic (e.g., *General Medicine*, *Pediatrics*, *Orthopedics*, *ENT*, *Cardiology*). Each card shows how many people are currently waiting and the average checkup time.
3. **Choose priority:**
   - **Normal** — standard queue order.
   - **Elderly (60+)** — priority placement ahead of standard tokens.
   - **Emergency** — urgent priority placed at the very front of the waiting line.
4. **Get your token:** Optionally enter a patient/attendant name and tap **Get OPD Token**. Your ticket appears as a physical-style token card (`MED-007`) and stays saved even if you refresh the page. You can even hold multiple stacked tokens (for family members) or look up an existing token by code.
5. **Track & respond:**
   - **Waiting:** Shows your exact position (`#2`), estimated wait in minutes, and who is currently inside the doctor's room. You can cancel a waiting token if needed (confirmation required).
   - **Called:** Your card highlights and pulses — and if **Voice Alerts** are enabled, your phone can speak your call aloud — telling you the exact room/counter to visit.
   - **Skipped:** If you stepped away and missed your turn, tap **Re-Queue** to jump right back into the waiting queue without visiting reception.

### B. Staff Console (`#/staff`) — *Designed for Reception & Doctor Desks*
1. **Pick a department** from the left sidebar (showing live waiting count and current token for each OPD).
2. **Operate the counter:**
   - **Call Next (`N`)** — automatically completes the current active token (if any) and calls the highest-priority waiting patient.
   - **Mark Done (`D`)** — finishes the current consultation.
   - **Recall (`R`)** — flashes the Display Board again and repeats the voice announcement if the patient hasn't arrived at the room yet.
   - **Skip (`S`)** — marks a no-show as *Skipped* (always asks for confirmation first).
   - **Quick Issue** — register a walk-in or emergency patient right from the counter.
   - **Re-Queue / Recall from Skipped tab** — bring a skipped patient back into the line or call them straight in.
3. **Keyboard Shortcuts (when not typing in a search/input box):**
   - `N` — Call Next
   - `D` — Mark Current Done
   - `R` — Recall Current Token
   - `S` — Skip Current Token (opens confirmation dialog)
   - `1`–`9` — Switch between departments
   - `?` — Open/close the Keyboard Shortcuts reference modal
   - `Esc` — Dismiss any open dialog

### C. Display Board (`#/board`) — *Designed for Waiting-Hall TVs*
1. **Choose layout mode:** View **All Departments** together in a grid, or switch to **Department-Wise** mode for a single clinic's dedicated screen.
2. **Enable Sound (Browser Policy):** Modern browsers block automatic speech until a user clicks once on the page. Click **Enable Audio** (or Replay) on the board header so voice announcements play automatically whenever staff call or recall a token.
3. **Go Fullscreen:** Click **Fullscreen** to hide browser bars and the top navigation strip for clean kiosk/TV presentation.
4. **Readability features:**
   - Oversized tabular token numbers (`48sp–76sp`) for 10-foot viewing.
   - 5.5-second **Flashing Call Alert** banner and card highlight on every new call or recall.
   - **Auto-scrolling** upcoming queue list so long waiting lists remain visible hands-free.

### D. Department Setup & Simulator (`#/setup`) — *Admin & Demo Controls*
1. **Manage Departments:** Add new departments (Name, 3-letter code prefix like `EYE`, Counter/Room name, Avg Consult Time `1–60 min`), pause/resume a department, or edit consultation duration (which immediately recalculates ETAs across all open tabs).
2. **Display & Voice Settings:** Switch the Display Board theme (**Calm Medical**, **High Contrast**, or **Dark Board**), change the app language (**EN / বাং / हिं**), and toggle TV voice announcements.
3. **Live Demo & Simulation Tools:**
   - **Live Simulation (`ON/OFF`, `1x–5x` speed):** Automatically issues realistic patient tokens and advances consultations so you can watch the queues and board move live.
   - **Seed Demo Crowd:** Adds a fresh batch of mixed Normal, Elderly, and Emergency patients across all active departments.
   - **Clear Queue / Delete Dept / Reset All Data:** Protected by confirmation dialogs to prevent accidental data loss.

---

## 3. How the Queue & System Flows Work

### End-to-End Token Lifecycle

```mermaid
stateDiagram-v2
    [*] --> WAITING: Patient or Staff issues token
    WAITING --> [*]: Patient cancels waiting token
    WAITING --> CALLED: Staff clicks Call Next (N)
    CALLED --> DONE: Staff clicks Mark Done (D) or calls next
    CALLED --> SKIPPED: Staff clicks Skip (S) + confirms
    WAITING --> SKIPPED: Staff skips waiting token + confirms
    SKIPPED --> WAITING: Patient or Staff clicks Re-Queue
    SKIPPED --> CALLED: Staff clicks Recall
    CALLED --> CALLED: Staff clicks Recall (R) [flashes + re-announces]
    DONE --> [*]
```

### Priority Ordering & ETA Calculation

Inside each department, waiting tokens are **never** strictly first-come-first-served when urgent cases arrive. Instead, `EtaCalculator` sorts waiting tokens deterministically:

1. **Priority Tier:** `EMERGENCY` (rank `0`) → `ELDERLY` (rank `1`) → `NORMAL` (rank `2`).
2. **FIFO Tie-Breaker:** Within the same priority tier, earlier `createdAtEpochMs` goes first (then `id` as a final deterministic tie-breaker).

**How Wait Time (ETA) is calculated:**
- If a patient is currently `CALLED` in the room:
  $$\text{servingOffset} = \max(1,\ \text{avgConsultMinutes} - \text{elapsedMinutesSinceCalled})$$
  If nobody is currently in the room, $\text{servingOffset} = 0$.
- For the $i$-th waiting patient (0-indexed in the sorted waiting queue):
  $$\text{queuePosition} = i + 1$$
  $$\text{estimatedWaitMinutes} = \text{servingOffset} + (i \times \text{avgConsultMinutes})$$

Every single action (`IssueToken`, `CallNext`, `MarkDone`, `SkipToken`, `RecallToken`, `RequeueToken`, `CancelToken`, `UpdateDepartment`, etc.) runs through the pure reducer `QueueEngine.reduce(...)` and recomputes positions and ETAs immediately.

### Multi-Tab Real-Time Sync Flow (Zero-Backend Architecture)

QueueCare runs 100% inside the browser using Kotlin/Wasm and syncs open tabs on the same origin in real time:

```mermaid
flowchart LR
    subgraph Tabs["Browser Tabs (Same Origin)"]
        P["Patient View (#/patient)"]
        S["Staff Console (#/staff)"]
        B["Display Board (#/board)"]
        D["Dept Setup (#/setup)"]
    end

    subgraph Core["Shared Kotlin Multiplatform Core (wasmJs)"]
        Store["QueueStore (StateFlow)"]
        Engine["QueueEngine + EtaCalculator"]
        Sim["LiveSimulator"]
        Bridge["BrowserBridge (expect/actual)"]
    end

    subgraph Browser["Browser Web APIs"]
        BC["BroadcastChannel"]
        LS["localStorage"]
        TTS["window.speechSynthesis"]
        Hash["location.hash & Fullscreen"]
    end

    P & S & B & D -->|dispatch QueueAction| Store
    Sim -->|automated actions| Store
    Store --> Engine
    Engine -->|new QueueSnapshot + CallAnnouncement| Store
    Store -->|StateFlow updates UI| P & S & B & D
    Store <-->|JSON SyncEnvelope| Bridge
    Bridge <--> BC & LS & TTS & Hash
```

1. Any tab dispatches a `QueueAction` to `QueueStore.dispatch(action)`.
2. `QueueEngine.reduce(...)` produces a new immutable `QueueSnapshot` with an incremented `version` and recomputed ETAs.
3. `QueueStore` updates its `StateFlow<QueueSnapshot>`, saves the snapshot JSON to `localStorage` (`queuecare_opd_snapshot_v1`), and broadcasts a `SyncEnvelope(senderTabId, snapshot)` on `BroadcastChannel("queuecare_opd_sync_v1")`.
4. Other open tabs receive the broadcast, ignore messages from their own `tabId`, verify `version >= localVersion` (or newer timestamp), recompute ETAs against local clock time, and update their UI—triggering flashing banners and localized TTS announcements on the Display Board and Patient View.
5. Theme, language, and voice preferences sync across tabs via `BroadcastChannel("queuecare_prefs_sync_v1")` and persist in `localStorage`.

---

## 4. Inside the Program (Technical Architecture)

### Technology Stack
- **Language & Multiplatform Target:** Kotlin Multiplatform targeting **WebAssembly (`wasmJs`)**
- **UI Framework:** **Compose Multiplatform** (Material 3) with responsive layouts (`390px` mobile, `1280px` desktop, `1920×1080` TV)
- **Build System:** **Kotlin Toolchain** (`./kotlin` / `.\kotlin.bat` self-bootstrapping wrapper with `project.yaml` and `module.yaml` configuration)
- **State Management:** Unidirectional data flow (`QueueAction` → pure `QueueEngine.reduce` → `StateFlow<QueueSnapshot>` in `QueueStore`)
- **Serialization:** Custom lightweight, reflection-free JSON codec (`QueueJsonCodec`) tailored for `wasmJs` without external JSON runtime overhead
- **Localization & Typography:** Built-in string tables (`Strings.kt`), localized speech synthesis (`SpeechLocalizer.kt`), and bundled Compose font resources (`Noto Sans`, `Noto Sans Bengali`, `Noto Sans Devanagari`)
- **Browser Interop (`src@wasmJs`):** Safe `js(...)` interop behind `expect object BrowserBridge` for:
  - `BroadcastChannel` (multi-tab real-time sync)
  - `localStorage` (state, patient token stack, and preferences persistence)
  - `window.speechSynthesis` (multilingual Text-to-Speech with feature detection & voice matching)
  - `window.location.hash` & `window.open` (hash routing compatible with GitHub Pages subpath `/Team0/`)
  - Fullscreen API (`requestFullscreen` / `exitFullscreen`)
- **CI/CD:** GitHub Actions (`.github/workflows/deploy.yml`) running unit tests, building the `wasmJs` release bundle, and deploying static files to GitHub Pages.

### Key Design Decisions
- **Hash Routing (`#/patient`, `#/staff`, `#/board`, `#/setup`):** GitHub Pages serves the app under `/Team0/` rather than `/`. Hash routing prevents 404 errors on refresh or when opening views in new tabs.
- **Deterministic Pure Domain Layer:** `shared/src/domain/` has zero browser or Compose dependencies, allowing all state transitions, priority rules, JSON serialization, and ETA math to be thoroughly unit-tested.
- **Safety Guardrails:** Destructive operations (`Skip Token`, `Cancel Token`, `Clear Department Queue`, `Delete Department`, `Reset All Data`) require explicit confirmation dialogs (`ConfirmActionDialog`).
- **Per-Surface Theming:** Patients, Staff, and the Display Board can independently use `Calm Medical`, `High Contrast`, or `Dark Board` themes without clashing across tabs.

---

## 5. Project Structure

```text
QueueCare/
├── .github/workflows/
│   └── deploy.yml                         # CI: runs tests, builds release wasmJs, deploys to GitHub Pages
├── project.yaml                           # Kotlin Toolchain modules (shared, webApp)
├── libs.versions.toml                     # Lifecycle Compose dependency catalog
├── kotlin / kotlin.bat                    # Self-bootstrapping Kotlin Toolchain wrappers
├── webApp/
│   ├── module.yaml                        # wasm-js/app entrypoint module
│   ├── src/main.kt                        # ComposeViewport mounting App()
│   └── resources/
│       ├── index.html                     # Loading spinner + Wasm bootstrap HTML
│       └── styles.css                     # Full-viewport canvas styling
└── shared/
    ├── module.yaml                        # kmp/lib module (wasmJs + Compose Multiplatform + resources)
    ├── composeResources/font/             # Bundled Noto Sans, Bold, Bengali, and Devanagari fonts
    ├── src/
    │   ├── App.kt                         # Root shell, top nav bar, hash router, clock & simulator loops
    │   ├── domain/
    │   │   ├── Models.kt                  # Priority, TokenStatus, Department, Token, QueueSnapshot, QueueAction
    │   │   ├── QueueEngine.kt             # Pure state reducer & token lifecycle transitions
    │   │   ├── EtaCalculator.kt           # Priority sorting & dynamic wait-time calculation
    │   │   └── QueueJsonCodec.kt          # JSON serialization/deserialization for sync & storage
    │   ├── platform/
    │   │   └── BrowserBridge.kt           # expect declarations for browser APIs + time formatters
    │   ├── state/
    │   │   ├── QueueStore.kt              # StateFlow store, localStorage hydration, BroadcastChannel sync
    │   │   ├── SeedData.kt                # 5 realistic govt OPD presets + demo crowd generator
    │   │   └── LiveSimulator.kt           # Background coroutine loop for 1x–5x live traffic simulation
    │   ├── i18n/
    │   │   ├── Strings.kt                 # Complete EN / BN / HI UI translations
    │   │   └── SpeechLocalizer.kt         # Localized TTS phrasing & phonetic token spelling
    │   ├── theme/
    │   │   ├── QueueCareTheme.kt          # Calm Medical, High Contrast, and Dark Board Material 3 themes
    │   │   └── StatusColors.kt            # Canonical status & priority colors + typography helpers
    │   └── ui/
    │       ├── components/CommonComponents.kt   # Shared badges, token text, confirmation dialogs
    │       ├── patient/                   # Mobile-first Patient View + tear-notch PhysicalTokenCard
    │       ├── staff/                     # Desktop Staff Console, dialogs & keyboard shortcut resolver
    │       ├── board/                     # 16:9 TV Display Board, flashing alerts, auto-scroll, TTS
    │       └── setup/                     # Department CRUD, theme/language/TTS settings & simulator UI
    ├── src@wasmJs/
    │   └── platform/BrowserBridge.wasmJs.kt     # actual JS interop implementations
    └── test/                              # Unit tests (QueueEngine, Codec, Helpers, Shortcuts, Board, Sync)
```

---

## 6. Build, Run, Test & Deploy

The `kotlin` (macOS/Linux) and `kotlin.bat` (Windows) scripts in the project root automatically download and run the pinned Kotlin Toolchain version (requires **JDK 21**).

### Run Locally in Your Browser
- **macOS / Linux:**
  ```bash
  ./kotlin run -m webApp
  ```
- **Windows (PowerShell / CMD):**
  ```powershell
  .\kotlin.bat run -m webApp
  ```

### Run Unit Tests
- **macOS / Linux:**
  ```bash
  ./kotlin test
  ```
- **Windows:**
  ```powershell
  .\kotlin.bat test
  ```

### Build Everything / Release Wasm Bundle
- **Full debug build:**
  ```bash
  ./kotlin build
  ```
- **Release Wasm bundle (used for GitHub Pages):**
  ```bash
  ./kotlin build -m webApp -v release
  ```
  The compiled static bundle is output to `build/tasks/_webApp_buildWasmJsAppWasmJsRelease/`.

### Automatic Deployment (GitHub Pages)
Pushing to `main` (or triggering **Actions → Deploy QueueCare to GitHub Pages → Run workflow**) runs `.github/workflows/deploy.yml`, which executes `./kotlin test`, builds the release `wasmJs` bundle, adds `.nojekyll`, and publishes directly to GitHub Pages.
