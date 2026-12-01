# QueueCare — OPD Queue & Token Board (Team-0 Hackathon Plan)

**Repository:** `https://github.com/0-Whoami/Team0`  
**Target Live URL:** `https://0-whoami.github.io/Team0/`  
**Tech Stack:** Kotlin Multiplatform (`wasmJs`) + Compose Multiplatform (Material 3) + Kotlin Toolchain

---

## 1. Requirements Checklist (From Problem Statement #6)

| Category | Requirement | Implementation Target |
| :--- | :--- | :--- |
| **Pages (4)** | Patient view | `#/patient` — Mobile-first token booking, live position, ETA & status tracker |
| | Staff console | `#/staff` — Desktop-first counter operations, shortcuts, confirmations |
| | Display board | `#/board` — 16:9 TV waiting-hall screen, 10-ft typography, TTS, auto-scroll |
| | Department setup | `#/setup` — Dept CRUD, counter names, avg consult time, demo presets & simulator |
| **Core Features** | Get token | Select dept + priority (`Normal`, `Elderly`, `Emergency`) + optional patient/attendant label |
| | Position and ETA | Live 1-based queue position + ETA in minutes dynamically updated |
| | Call next / skip / recall / done | Full staff controls + `Re-queue` for skipped tokens |
| | Per-department queues | Independent queues & token prefixes per OPD (e.g. `MED-001`, `PED-004`) |
| | Priority tokens | `Emergency` > `Elderly` > `Normal` priority sorting + distinct badges |
| | Avg consult-time ETA | ETA computed from configured/rolling avg consult duration × effective queue ahead |
| **Userflow** | End-to-end lifecycle | `Token → track → called → done or skipped → re-queue` |
| **UI/UX** | Readable from 10 ft | Display board uses high-contrast layout & `48sp–96sp` bold tabular numerals |
| | Flashing call alert | Animated pulsing/flashing highlight banner when a token is called/recalled |
| | Large token typography | Oversized monospace/tabular token codes across Patient & Display Board |
| | Staff keyboard shortcuts | `N` Call Next, `D` Done, `S` Skip, `R` Recall, `1–9` Dept switch, `?` Help overlay |
| | Status colour system | Consistent color tokens for `WAITING`, `CALLED`, `DONE`, `SKIPPED` + priorities |
| | Confirmation on destructive actions | Confirmation modal before `Skip`, `Reset Queue`, `Delete Department`, `Reset All` |
| **Advanced Frontend** | Simulated live updates | Toggleable simulator generating realistic patient arrivals & completions |
| | Multi-tab sync (`BroadcastChannel`) | Real-time sync across Patient, Staff, Board, and Setup tabs + `localStorage` persistence |
| | ETA recomputation on each action | Deterministic recompute on every issue, call, skip, recall, done, re-queue, setup edit |
| | Auto-scrolling board | Smooth continuous/step auto-scroll for waiting queue overflow on TV board |
| | Text-to-speech (Web Speech API) | `window.speechSynthesis` announces `"Token <CODE>, please proceed to <DEPT>, <COUNTER>"` |
| **Responsiveness** | Mobile patient / Desktop staff / TV 16:9 | Adaptive layouts tested at `390×844`, `1280×800`, and `1920×1080` |
| **Theme** | Calm medical blues / High-contrast / Dark board | 3 switchable theme presets (`CalmMedical`, `HighContrastBoard`, `DarkBoard`) |

---

## 2. System Architecture & Data Flow

```mermaid
flowchart LR
    subgraph Tabs["Browser Tabs (Same Origin)"]
        P["Patient View (#/patient)"]
        S["Staff Console (#/staff)"]
        B["Display Board (#/board)"]
        D["Dept Setup (#/setup)"]
    end

    subgraph Core["Shared KMP State & Domain (wasmJs)"]
        Store["QueueStore (StateFlow)"]
        Engine["QueueEngine + EtaCalculator"]
        Sim["LiveSimulator"]
        Bridge["BrowserBridge (expect/actual)"]
    end

    subgraph WebAPIs["Browser Web APIs"]
        BC["BroadcastChannel"]
        LS["localStorage"]
        TTS["window.speechSynthesis"]
        Hash["location.hash"]
    end

    P & S & B & D -->|dispatch Action| Store
    Sim -->|dispatch simulated Action| Store
    Store --> Engine
    Engine -->|new QueueSnapshot + CallEvent| Store
    Store -->|StateFlow| P & S & B & D
    Store <-->|sync JSON| Bridge
    Bridge <--> BC & LS & TTS & Hash
```

### Core Data Models (`domain/Models.kt`)

- `Priority`: `EMERGENCY`, `ELDERLY`, `NORMAL`
- `TokenStatus`: `WAITING`, `CALLED`, `DONE`, `SKIPPED`
- `Department`:
  - `id: String`, `name: String`, `codePrefix: String` (e.g. `"MED"`), `counterName: String` (e.g. `"Room 102"`), `avgConsultMinutes: Int`, `nextSequence: Int`, `isActive: Boolean`
- `Token`:
  - `id: String`, `code: String` (e.g. `"MED-014"`), `departmentId: String`, `patientLabel: String`, `priority: Priority`, `status: TokenStatus`, `createdAtEpochMs: Long`, `calledAtEpochMs: Long?`, `completedAtEpochMs: Long?`, `recallCount: Int`, `queuePosition: Int?`, `estimatedWaitMinutes: Int?`
- `CallAnnouncement`:
  - `eventId: String`, `tokenCode: String`, `departmentName: String`, `counterName: String`, `priority: Priority`, `isRecall: Boolean`, `triggeredAtEpochMs: Long`
- `BoardThemeMode`: `CALM_MEDICAL`, `HIGH_CONTRAST`, `DARK_BOARD`
- `QueueSnapshot`:
  - `version: Long`, `updatedAtEpochMs: Long`, `departments: List<Department>`, `tokens: List<Token>`, `latestAnnouncement: CallAnnouncement?`, `simulationEnabled: Boolean`

### ETA Formula (`domain/EtaCalculator.kt`)

For each active department:
1. Active waiting tokens are sorted by `(priority.rank ASC, createdAtEpochMs ASC)`.
2. Check if a token is currently `CALLED` (being served):
   - Remaining consult time for current patient ≈ `max(1, avgConsultMinutes - elapsedMinutesSinceCalled)` (if no one is `CALLED`, offset = `0`).
3. For the `i`-th waiting token (`0`-indexed in sorted waiting list):
   - `queuePosition = i + 1`
   - `estimatedWaitMinutes = currentServingOffset + (i * avgConsultMinutes)`
4. On every `DONE`, optionally blend `actualConsultDuration` into a rolling weighted average (clamped to `[2, 45]` mins) or keep configured `avgConsultMinutes` transparent in UI (`~X min/patient`).

---

## 3. Phased Team Workflow

### Phase 0 — Foundation & Repo Bootstrap (1 Lead Developer, ~30–45 min)

**Goal:** Push working skeleton + frozen contracts to `https://github.com/0-Whoami/Team0` and enable GitHub Pages deployment before anyone branches off.

1. **Git & GitHub Setup:**
   - `git init`, set remote `origin` to `https://github.com/0-Whoami/Team0.git`, push starter + `PLAN.md` + `AGENTS.md` + `docs/AGENT_PROMPTS.md` to `main`.
2. **Add GitHub Pages Workflow (`.github/workflows/deploy.yml`):**
   - Trigger on push to `main`.
   - Set up JDK 17/21, run `./kotlin build` (verify exact dist output path in `build/` for `webApp`), upload artifact with `actions/upload-pages-artifact`, deploy with `actions/deploy-pages`.
   - Enable GitHub Pages in Repo Settings → Pages → Source: **GitHub Actions**.
3. **Implement Frozen Core Modules:**
   - `shared/src/domain/Models.kt`, `QueueEngine.kt`, `EtaCalculator.kt`
   - `shared/src/platform/BrowserBridge.kt` (`expect` interfaces) + `shared/src@wasmJs/platform/BrowserBridge.wasmJs.kt` (`actual` JS interop for `BroadcastChannel`, `localStorage`, `speechSynthesis`, `location.hash`, `window.open`, `fullscreen`)
   - `shared/src/state/QueueStore.kt`, `SeedData.kt`, `LiveSimulator.kt`
   - `shared/src/theme/QueueCareTheme.kt`, `StatusColors.kt`
   - `shared/src/App.kt` (Hash router + top bar with view tabs + "Open Board in New Tab" button + Theme selector)
4. **Add Unit Tests (`shared/test/`):**
   - Priority ordering (`EMERGENCY > ELDERLY > NORMAL` + FIFO)
   - State transitions (`Token → Called → Done`, `Token → Called → Skipped → Re-queue`)
   - ETA recomputation after every action
5. **Merge Phase 0 to `main`**. All 4 teammates pull `main` and create their feature branches.

---

### Phase 1 — Parallel Feature Tracks (4 Teammates + AI Agents Simultaneously)

| Track | Branch | Owned Folder | Primary Focus |
| :--- | :--- | :--- | :--- |
| **Track A** | `feat/track-a-patient` | `shared/src/ui/patient/` | Mobile-first Patient Token & Live Tracker |
| **Track B** | `feat/track-b-staff` | `shared/src/ui/staff/` | Desktop Staff Console, Shortcuts & Confirmations |
| **Track C** | `feat/track-c-board` | `shared/src/ui/board/` | 16:9 TV Display Board, Flashing Alert, Auto-Scroll, TTS |
| **Track D** | `feat/track-d-setup-sync` | `shared/src/ui/setup/` (+ `wasmJs` QA) | Department Setup, Simulator Controls, Multi-tab & Deploy QA |

#### Track A: Patient View (`ui/patient/`)
- **Mobile-first layout** (`maxWidth = 520.dp` centered on large screens, full-width on phones).
- **Get Token Card:** Department selector chips/cards (showing current wait count & avg consult time), Priority selector (`Normal`, `Elderly (60+)`, `Emergency`), optional Patient/Attendant Name input, large `"Get OPD Token"` CTA.
- **My Active Token Tracker:** Stores `myTokenId` in `localStorage` (survives refresh!). Displays:
  - Huge token code (`MED-014`)
  - Status pill (`WAITING`, `CALLED — GO TO ROOM 102!`, `SKIPPED`, `DONE`)
  - Live queue position (`#3 in queue`) & dynamic ETA (`~18 mins`)
  - Visual progress stepper: `Issued → Waiting → Called → Done`
  - **If `CALLED`:** Highlighted urgent banner + chime/vibration cue option
  - **If `SKIPPED`:** Clear `"You were skipped"` banner with one-tap **"Re-Queue Me"** button (userflow completion!)
  - Quick `"Track another token by code"` lookup input for attendants.

#### Track B: Staff Console (`ui/staff/`)
- **Desktop-first 2-pane layout:** Left sidebar = Department list with live waiting counts & active token badge; Main workspace = Active Serving Card + Action Toolbar + Waiting Queue Table + Skipped Queue drawer/tab.
- **Primary Actions:**
  - `Call Next` (calls highest-priority waiting token)
  - `Done` (marks current `CALLED` token completed)
  - `Recall` (re-triggers flash & TTS announcement on Display Board without losing turn)
  - `Skip` (**requires Confirmation Dialog** — moves token to `SKIPPED`)
  - `Re-queue` (moves a `SKIPPED` token back to `WAITING`)
  - `Walk-in / Emergency Quick-Issue` button right from reception desk.
- **Keyboard Shortcuts:**
  - `N`: Call Next | `D`: Mark Done | `R`: Recall | `S`: Skip (opens confirm dialog) | `1–9`: Switch Department | `?`: Toggle Shortcuts Legend Modal.
  - Ensure shortcuts don't fire while typing inside a `TextField`!

#### Track C: Waiting-Hall Display Board (`ui/board/`)
- **16:9 TV & 10-ft readability layout:**
  - Top bar: Hospital OPD title (`QueueCare Govt. OPD`), live digital clock, active theme toggle (`Calm Blue` / `High Contrast` / `Dark Board`), TTS Mute/Unmute + `"Enable Audio"` banner (required by browser autoplay policies), Fullscreen button.
  - **Hero Now-Serving Zone (Left / Top 55%):** Oversized cards (`48sp–96sp` bold tabular token codes) per active department showing `Token Code`, `Department`, `Counter/Room`, and `Priority` badge.
  - **Flashing Call Alert:** Whenever `latestAnnouncement.eventId` changes, trigger a 5-second animated pulsing/flashing highlight banner + border glow on the newly called/recalled card.
  - **Upcoming Queue Zone (Right / Bottom 45%):** Auto-scrolling list (`LaunchedEffect` smooth scroll loop that pauses briefly at top/bottom and restarts) showing next waiting tokens, priority tags, and ETA.
  - **Web Speech API TTS:** Speak `"Attention please. Token M E D 0 1 4, please proceed to General Medicine, Room 102"` (format token code cleanly so speech engine reads letters/digits clearly) when `latestAnnouncement` updates and TTS is enabled.

#### Track D: Department Setup + Simulator + Deployment (`ui/setup/` & QA)
- **Department Setup Page:**
  - Add new department (Name, 3-letter Prefix, Counter/Room, Avg Consult Time slider `2–30 min`).
  - Edit existing department's consult time & counter (immediately triggers `EtaCalculator` recomputation across all open tabs!).
  - Toggle department active/paused or Delete (**with Confirmation Dialog**).
- **Simulation & Demo Control Panel:**
  - Toggle **Live Simulation** (`ON/OFF`) + speed (`Normal` / `Fast 3x` for hackathon judges).
  - One-click **Seed Realistic Crowd** (adds 12–15 mixed Normal/Elderly/Emergency tokens across departments).
  - **Reset All Data** (**with Confirmation Dialog**).
- **Cross-Cutting Verification:**
  - Verify `BroadcastChannel` + `localStorage` edge cases (multiple tabs, refresh recovery).
  - Verify `.github/workflows/deploy.yml` builds and publishes cleanly to `https://0-whoami.github.io/Team0/`.

---

### Phase 2 — Integration & Verification (~30–45 min)

1. Merge Tracks A, B, C, D into `main` sequentially (resolving any minor UI component conflicts).
2. Run `./kotlin test` and `./kotlin build`.
3. Open **3 browser windows side-by-side** on the deployed GitHub Pages URL:
   - Window 1: **Display Board** (`#/board`, Fullscreen/16:9, TTS enabled, Dark or High-Contrast mode)
   - Window 2: **Staff Console** (`#/staff`)
   - Window 3: **Patient View** (`#/patient`, mobile width `390px`)
4. Execute full verification matrix:
   - Issue `Normal`, `Elderly`, and `Emergency` tokens in Patient View → verify priority jump & ETA update in all 3 windows instantly.
   - Press `N` in Staff Console → verify Display Board flashes + speaks TTS announcement + Patient View flips to `CALLED`.
   - Press `S` → confirm dialog → verify token moves to `SKIPPED` in Staff & Patient → click `Re-Queue` in Patient View → verify token re-enters queue and ETAs recompute.
   - Edit Dept avg consult time in `#/setup` → verify ETAs recalculate immediately across all tabs.

---

## 4. Hackathon 3-Minute Live Demo Script

1. **Hook (20s):** Govt hospital OPDs have crowded waiting halls, missed turns, and zero ETA visibility. Show our live GitHub Pages URL running 100% client-side in Kotlin/Wasm with real-time multi-tab sync.
2. **Multi-Screen Setup (20s):** Click *"Open Display Board"* + *"Open Mobile Patient View"* side-by-side with *Staff Console*.
3. **Priority & ETA (45s):** Issue a Normal token on Mobile (`#5, ~25m`), then an **Emergency** token → watch Emergency jump to `#1` and Normal's ETA update instantly across all tabs.
4. **Live Call + TTS + Flash (45s):** Press `N` in Staff Console → TV Board flashes with 10-ft typography and announces via Web Speech API; Mobile Patient screen turns green/amber with room directions.
5. **Skip → Re-queue & Setup (30s):** Demonstrate destructive confirmation on `Skip`, Patient self `Re-queue`, `Dark / High-Contrast` TV board themes, and changing consult duration in `#/setup`.
6. **Simulation Finale (20s):** Toggle `Live Simulation (3x)` to show auto-scrolling board & continuous live queue movement.
