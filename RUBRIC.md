# FINAL EXAM (UAS) — IF570L Lab Mobile Application Programming
**Odd Semester Academic Year 2026/2027**  
**Study Program Informatics — Faculty of Informatics and Engineering**  
**Universitas Multimedia Nusantara**

- **Subject:** IF570L Lab Mobile Application Programming
- **Lecturer(s):** Alexander Waworuntu, S.Kom., M.T.I. & Ester Lumba, S.Si., M.Kom.
- **Form:** Case Study
- **Time:** 100 minutes (Take Home)

---

## EXAM CONDITIONS / INSTRUCTIONS

1. This lab final exam must be completed in your Assigned groups.
2. Project files must be submitted individually via the e-learning system. Ensure every member of your group uploads the exact same, identical files.
3. Carefully review the list of required files to be submitted.
4. Combine all required files into a single `.zip` archive named: `[GroupName]_[AppName].zip`.

---

## COURSE SUB LEARNING OUTCOMES (SUB-CLO)

| Code | Description | ELO |
|---|---|---|
| Sub-CLO 1 | Students can propose, build, and evaluate a novel mobile application that addresses a real-world business or societal problem, justifying the solution's value proposition and assessing its impact (C6). | ELO 3 |
| Sub-CLO 3 | Students can build mobile applications with a clean, layered (MVVM) architecture, integrating local and remote data sources, and justify their architectural and data-management design decisions (C6, with justification at C5). | ELO 7 |
| Sub-CLO 4 | Students can integrate native device features and background processes into a mobile application, critiquing their impact on application performance and user experience (C6, with critique at C5). | ELO 7 |

---

## EXAM OVERVIEW

This is a group-based practical exam continuing directly from your Midterm Case Study. Each group must **complete the entire application** that was proposed and whose UI layer was built for the midterm, turning it from a UI prototype into a fully working, real-world-ready mobile app.

**Scope:** All course material — Compose Layout, UI Theming, State Management, Navigation, MVVM, Room & SQLite, Ktor/Serialization/Coil, GPS & Camera, online database, Auth/Data Persistence, WorkManager & Notifications.

**Main focus:**
1. All features of the proposed app are completed and working (no dummy-only screens left).
2. At least **1 working native device feature** (real integration, not a mockup).
3. An **online database** (any technology of your choice).
4. **Offline-first capability:** the app remains fully usable without internet, and local data **automatically synchronizes** with the online database once the connection is back.

---

## TASK REQUIREMENTS

### A. Technical Requirements

1. **Complete features** — every core feature promised in your proposal is implemented end-to-end (`UI → ViewModel → data layer`). Navigation between all screens works without dead ends.
2. **Native device feature (minimum 1)** — real integration, e.g., camera, GPS/location, biometric, sensors, notifications, file/media access, etc. It must have a meaningful role in the app's use case (not decorative), with proper permission handling.
3. **Online database (free choice)** — e.g., Supabase, Firebase, Appwrite, or your own backend/REST API. Must support at least Create, Read, Update, and Delete (CRUD) on the app's main data.
4. **Offline-first with automatic sync:**
   - Local database (Room/SQLite or equivalent) is the app's **single source of truth**; the UI reads from local data.
   - All main CRUD operations work **while offline**; changes made offline are queued.
   - When connectivity returns, queued changes are **synchronized automatically** (e.g., WorkManager or connectivity observer) without the user pressing any manual button.
   - Handle basic conflict/duplication cases (e.g., no duplicate records after repeated sync; define and explain your conflict strategy).
   - Show a sync status indicator to the user (e.g., synced / pending / offline).
5. **Architecture** — MVVM with clearly separated layers (UI, ViewModel, Repository, local and remote data sources). Be prepared to justify your design decisions.
6. **Authentication / data persistence** — if relevant to your app, implement login/session persistence (e.g., DataStore).
7. **UI/UX** — keep the custom Material 3 theme from the midterm, refined based on feedback; handle loading, empty, and error states.

### B. Non-Technical Requirements

1. **Showcase Video** — create a video that presents your app as a finished work. It must contain documentation of the process of building the app (e.g., ideation, design, coding, testing, teamwork moments) and show how the app is used in everyday life. Creativity is part of the assessment.
2. **HKI (Intellectual Property Rights) registration documents** — prepare the complete documents required to register your app as a copyrighted work (software). The detailed checklist and templates will be provided by the lecturer.

---

## SUBMISSION REQUIREMENTS

Each group must submit (all inside one `.zip`):
1. **Android Studio Project** — complete project folder (source code). Remove the `build/` folders; do not include secret keys in plain form that cannot be revoked (use a non-production key for the online database).
2. **APK file** — a working, installable APK built from the project.
3. **Demo Video (max 5 minutes)** — demonstrate the app and explain your claims against the technical rubric: show each completed feature, the native feature, online database CRUD, and offline-first behavior (`turn off internet → use the app → turn internet back on → show automatic sync`), plus architecture explanation.
4. **Showcase Video** — see Non-Technical Requirements.
5. **HKI Document Completeness** — complete set of documents for HKI registration.

---

## GRADING RUBRIC

### GENERAL RUBRIC

| No. | Criterion | Weight |
|---|---|---|
| **TECHNICAL (60)** | | |
| 1 | Feature Completeness & Functionality | 12 |
| 2 | Native Device Feature Integration | 8 |
| 3 | Online Database (CRUD & Remote Integration) | 10 |
| 4 | Offline-First & Automatic Sync | 15 |
| 5 | Architecture & Code Quality (MVVM) | 8 |
| 6 | UI/UX Quality & Robustness | 7 |
| **NON-TECHNICAL (40)** | | |
| 7 | Showcase Video (process, daily-life usage, creativity) | 20 |
| 8 | HKI Document Completeness | 15 |
| 9 | Demo Video & Submission Completeness | 5 |
| | **Total** | **100** |

---

### DETAILED RUBRIC – TECHNICAL

#### 1. Feature Completeness & Functionality (Weight 12)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | App does not run/install, or no features beyond the midterm UI. |
| Poor | 2 | Less than half of the proposed features work; many screens still dummy-only; frequent crashes. |
| Satisfactory | 6 | About half to most features work, but several core features are incomplete or fail in common scenarios. |
| Good | 9 | Nearly all proposed features work end-to-end; minor bugs that do not block the main flow. |
| Excellent | 12 | All proposed features work end-to-end, stable across the main and edge flows; the app solves the problem stated in the proposal. |

#### 2. Native Device Feature Integration (Weight 8)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No native feature, or only a UI mockup. |
| Poor | 2 | Native feature present but crashes/unreliable; permission not handled. |
| Satisfactory | 6 | Native feature works but is not meaningfully tied to the app's use case, or permission denial is not handled. |
| Good | 9 | At least 1 native feature works reliably with proper runtime-permission handling and supports the app's use case. |
| Excellent | 12 | Native feature(s) are well integrated into the core flow, handle permissions/denial/lifecycle correctly, and the group can critique their impact on performance/battery/UX. |

#### 3. Online Database (Weight 10)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No online database; data only local/dummy. |
| Poor | 2 | Online database connected but only one operation works (e.g., read only), or data is hardcoded. |
| Satisfactory | 6 | CRUD partially works; errors (network failure, empty response) not handled. |
| Good | 9 | Full CRUD works against the online database for the main data; basic error handling. |
| Excellent | 12 | Full CRUD for all main entities, clean remote data source (DTO mapping, serialization), proper error/loading handling, and basic security (no exposed secrets, sensible access rules/auth). |

#### 4. Offline-First & Automatic Sync (Weight 15)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | App fails or shows nothing without internet. |
| Poor | 2 | Local storage exists but the app is only partly usable offline; no sync back to the online database. |
| Satisfactory | 6 | Read works offline from local data, but offline create/update/delete is not supported, or sync requires a manual action. |
| Good | 9 | Full CRUD works offline with local data as the UI source; changes sync automatically when back online; minor issues (e.g., duplicates or missing status indicator). |
| Excellent | 12 | Local DB is the single source of truth; offline changes are queued and synced automatically and reliably (no duplicates/data loss); conflict strategy defined and explained; sync status visible to the user; behavior proven in the demo video (offline → online). |

#### 5. Architecture & Code Quality — MVVM (Weight 8)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | All logic is inside composables; no layering. |
| Poor | 2 | ViewModel exists but business/data logic is still mixed in the UI. |
| Satisfactory | 6 | Layers partially separated; Repository missing or inconsistently used; weak justification. |
| Good | 9 | Clear MVVM layers (UI, ViewModel, Repository, local/remote sources); reasonable naming and structure. |
| Excellent | 12 | Clean, consistent layered architecture with unidirectional data flow, clear separation of concerns, readable code, and well-justified architectural/data-management decisions. |

#### 6. UI/UX Quality & Robustness (Weight 7)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | UI broken or reverted to default template. |
| Poor | 2 | Inconsistent UI; no loading/empty/error states. |
| Satisfactory | 6 | Consistent theme, but states (loading/empty/error) partly missing; limited responsiveness. |
| Good | 9 | Consistent custom theme, handles most states, usable on different screen sizes. |
| Excellent | 12 | Polished, user-centered UI refined from feedback; all states handled; responsive; smooth interaction. |

---

### DETAILED RUBRIC – NON-TECHNICAL

#### 7. Showcase Video (Weight 20)
Assessed aspects:
- **(a) process documentation** (ideation → design → development → testing → teamwork)
- **(b) real-life usage** (how the app is used in daily life, with a believable scenario)
- **(c) creativity & originality** (storytelling, concept, visual/audio style)
- **(d) production quality** (clear audio, readable visuals, editing)

| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No showcase video submitted, or it is merely a copy of the demo video. |
| Poor | 2 | Video present but contains only a screen recording; little/no process documentation or daily-life context; poor audio/visual. |
| Satisfactory | 6 | Contains some process documentation or some usage scenarios but not both; story is generic; production quality is average. |
| Good | 9 | Contains both process documentation and daily-life usage; clear storyline; good production quality; within time limit. |
| Excellent | 12 | Compelling and original storytelling; complete and engaging process documentation; realistic daily-life usage that shows the app's value; excellent creativity and production quality; within time limit. |

#### 8. HKI Document Completeness (Weight 15)
Assessed on the completeness, correctness, and consistency of every document in the checklist provided by the lecturer (e.g., creator data form, work description, user manual, originality statement, copyright transfer statement if applicable, work sample such as screenshots/source-code excerpts).

| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No HKI documents submitted. |
| Poor | 2 | Less than half of the required documents; many incomplete or inconsistent. |
| Satisfactory | 6 | About half to most documents present, but several are incomplete or contain errors (names, titles, descriptions inconsistent). |
| Good | 9 | All documents present and mostly correct; minor omissions. |
| Excellent | 12 | All documents complete, accurate, consistent with the submitted app, neatly formatted, and ready to be filed. |

#### 9. Demo Video & Submission Completeness (Weight 5)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | One or more required files are missing entirely (project, APK, demo video, showcase video, or HKI documents). |
| Poor | 2 | All files present but severely incomplete (APK fails to install; demo does not show the app working). |
| Satisfactory | 6 | All present, but the demo video does not map claims to the technical rubric or does not show offline/sync behavior. |
| Good | 9 | All present and functional; demo video covers most technical rubric claims within the time limit. |
| Excellent | 12 | All present, polished, correctly named/zipped; demo video (≤ 5 min) systematically demonstrates every technical rubric criterion, including offline → online automatic sync. |
