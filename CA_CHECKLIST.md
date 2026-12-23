# Pioneer6 · CA checklist by developer

**Start with your role** · [Login](#1-login-and-logout) · [Sleep](#2-sleep) · [Nutrition](#3-nutrition) · [Exercise](#4-exercise) · [Chatbot and dashboard](#5-chatbot-and-dashboard) · [Agent](#6-agentic-ai) · [JWT](#7-jwt-security) · [Integration and user profile](#8-integration-and-user-profile)

[Run the app](README.md#run-locally) · [MySQL setup](BACKEND.md#fresh-isolated-mysql-setup) · [File map](OVERVIEW.md) · [Find your branch](INTEGRATION_HANDOVER.md#find-your-branch) · [Submission](#final-team-check)

**Baseline** · [dv at f7638a1](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/f7638a12fc130e6cbe52e2299426f26437cf679f) · 23 Dec 2026. Status reflects the integrated code and [recorded tests](INTEGRATION_HANDOVER.md#test-evidence). Check off remaining tasks after they work together on `dv`. Add a commit or PR link beside each completed item so the next person can verify it.

## What counts towards the CA

**Four of eight planned features have working evidence.** The next priorities are saving new entries, deleting entries and connecting a real chatbot. Start the agent's tool design in parallel. The count tracks progress only.

| CA feature | Baseline evidence | Next result to show | Lead |
|---|---|---|---|
| Login and logout | Working | Change accounts without exposing the previous user's data | [Login](#1-login-and-logout) |
| Create | Missing | Enter data on Android and retrieve it after restart | [Record developers](#shared-record-work) |
| Retrieve | Working | Show current and historical entries from MySQL | [Records](#shared-record-work) and [Home](#5-chatbot-and-dashboard) |
| Update | Working | Edit a saved entry and verify the changed total | [Record developers](#shared-record-work) |
| Delete | Missing | Remove an owned entry and verify it stays absent | [Record developers](#shared-record-work) |
| Chatbot | Scaffold only | Send a new question through .NET and display a real model reply | [bbcares1](#5-chatbot-and-dashboard) |
| Agentic AI | Missing | Show dynamic tool selection and two different decisions | [Agent](#6-agentic-ai) |
| JWT security | Working | Show protected access, expiry and logout revocation | [JWT](#7-jwt-security) |

**How to read the brief** · The *Mobile Application Development CA* brief, pp. 1–3, requires an integrated solution with at least one feature per member. Login and logout count together. Each CRUD operation counts once across all record types. The chatbot brings the mandatory set to six. JWT and agentic AI are optional in the brief, and each counts once. This eight-person plan uses both to reach eight. Dashboard and profile work support the integrated features. The table on p. 3 gives them no separate count.

**Team choices** · The three-category split, blue XML screens, View Binding, proposed routes, test values and demo order below are implementation choices. Signup, durable profile settings, photo analysis and screen-time tracking are outside the required list. Prioritise the eight planned features.

## Who starts where

These are the eight developer roles. **bbcares1 owns both chatbot and dashboard.** The eighth developer owns integration and user profile. Fill in the five unconfirmed names when the team agrees.

| Area | Developer | First coordination step |
|---|---|---|
| [Login and logout](#1-login-and-logout) | Owen | Agree with Ryan how expired sessions return to login. |
| [Sleep](#2-sleep) | To confirm | Agree with exercise on the shared date and deletion rules. |
| [Nutrition](#3-nutrition) | To confirm | Agree whether meal deletion needs a schema change. |
| [Exercise](#4-exercise) | To confirm | Reuse the shared record form and keep sleep optional. |
| [Chatbot and dashboard](#5-chatbot-and-dashboard) | bbcares1 | Own Home, card totals and chat. Agree on navigation with the integration developer. |
| [Agent](#6-agentic-ai) | To confirm | Agree on the goal source, available tools and permitted actions. |
| [JWT](#7-jwt-security) | Ryan | Check new protected routes with each developer. |
| [Integration and user profile](#8-integration-and-user-profile) | To confirm | Connect screens, coordinate migrations and own the profile editor, goals and end-to-end checks. |

**Before the record developers start** · Reuse the [retrieval code](INTEGRATION_HANDOVER.md#fan_retrieve) and [Jialu's editor](INTEGRATION_HANDOVER.md#jia_update_v2) across all categories. Check with [Junie](INTEGRATION_HANDOVER.md#featuredelete_junie) for unpublished delete changes before writing another version. Each category developer handles their own Android, API and MySQL changes.

## 1. Login and logout

**Owen** · Verify the existing flow. [LoginActivity.performLogin](frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) → [LoginRepository](frontend/AndroidApp/app/src/main/java/com/example/androidapp/Login/LoginRepository.kt) → [LoginController](backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) → [AuthService.LoginAsync](backend/AndroidBackend/AndroidBackend/Services/AuthService.cs). [AccountActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/AccountActivity.kt) handles logout with Ryan's session code.

- [ ] Use two **MySQL** test accounts. Check blank input, wrong password, unavailable backend and successful login. Preserve a clear error and allow retry.
- [ ] Sign out at **Profile → Account and sign out → Log out**. Verify Back and a cold restart cannot reopen Home. Check the device-only warning when the server cannot confirm logout.
- [ ] With bbcares1 and the integration and user profile developer, sign in as the second user. Confirm the first user's records, profile draft and any saved conversations disappear.

**Demo** · Show one failed login, a successful login, logout and the second account. Registration is a separate team decision.

## Shared record work

The existing editor already updates records. **Preview daily totals only changes local state.** A seeded SQL row also cannot demonstrate mobile creation.

| Category | Existing GET and PUT base path | Proposed POST body | Proposed DELETE target |
|---|---|---|---|
| Sleep | `/api/records/sleep` | `date, sleepHours` | `/api/records/sleep/{id}` |
| Nutrition | `/api/meals` | `date, name, calories` | `/api/meals/{id}` |
| Exercise | `/api/records/exercise` | `date, activity, exerciseMinutes` | `/api/records/exercise/{id}` |

GET reads the list. PUT already appends `/{id}`. The proposed POST uses the list path. Agree these new routes before coding. Use `yyyy-MM-dd` and take the owner from the verified token.

- [ ] **Together** · Decide which developer edits the shared [history sheets](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt), [forms](frontend/AndroidApp/app/src/main/java/com/example/androidapp/UpdateActivity.kt), [Retrofit definitions](frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/WellnessApiService.kt) and [repository](frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/WellnessRepository.kt). Merge that shared work once.
- [ ] **Sleep and exercise** · Decide how to handle legacy rows containing both. We suggest creating separate rows going forward. For a combined row, preserve the other category on delete and agree how to split a date change. Until then, prevent a silent change to both.
- [ ] **Each owner** · Add a clearly labelled save action and confirmed delete. Validate in Android and .NET, persist with [WellnessDbContext](backend/AndroidBackend/AndroidBackend/Data/WellnessDbContext.cs), refresh history and Home after success, and retain input on failure. Follow the [existing update checks](backend/AndroidBackend/AndroidBackend/Services/UpdateService.cs).
- [ ] **Each owner with Ryan** · Verify a second user cannot read, edit or delete the first user's row by ID. Confirm an unauthorised attempt leaves the row unchanged.

## 2. Sleep

**Start here** · [RecordsFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) → [GetSleepRecords](backend/AndroidBackend/AndroidBackend/Controllers/RecordsController.cs) → [WellnessRecord](backend/AndroidBackend/AndroidBackend/Models/WellnessRecord.cs).

- [ ] Add sleep from Android with only a date and sleep hours. Keep the existing 0–24 range and support decimals. Reject a missing value and 25 hours.
- [ ] Confirm deletion of a sleep-only entry. For a combined entry, verify the exercise minutes and activity survive.
- [ ] **Demo** · Enter 7.5 hours → restart → find the entry by date → edit to 8 → delete → refresh. Check the change in the sleep total at each step. Move a second sleep entry to yesterday and verify it stays out of today's total.

## 3. Nutrition

**Start here** · [MealsFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) → [MealsController](backend/AndroidBackend/AndroidBackend/Controllers/MealsController.cs) → [Meal](backend/AndroidBackend/AndroidBackend/Models/Meal.cs).

- [ ] Save a meal name, date and whole-number calories. Reject a blank name or negative calories. Allow several meals on one day.
- [ ] Agree on deletion with the integration and user profile developer. `Meals` currently has no `Deleted` flag. If adding one, update the schema, list, detail and edit queries together.
- [ ] **Demo** · Start with no meals for today. Add meals at 300 and 500 kcal → search by name → change 500 to 550 → verify 850 → delete the 300 kcal meal → reopen and verify 550.

## 4. Exercise

**Start here** · [Exercise history](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheets.kt) → [GetExerciseRecords](backend/AndroidBackend/AndroidBackend/Controllers/RecordsController.cs) → [UpdateExerciseAsync](backend/AndroidBackend/AndroidBackend/Services/UpdateService.cs).

- [ ] Save an activity, date and whole minutes independently of sleep. Reject blank activity or fewer than one minute. Allow separate activities on the same day.
- [ ] Delete only the selected activity. Confirm any sleep value sharing its row remains visible.
- [ ] **Demo** · Log a 20-minute walk and a 15-minute cycle → verify 35 minutes → change cycling to 25 → verify 45 → cancel deletion once → delete the walk → reopen and verify 25.

## 5. Chatbot and dashboard

**bbcares1** · Own the Home screen and chatbot. Agree with the [integration and user profile developer](#8-integration-and-user-profile) on how the profile card opens the editor and how Home opens chat.

### Dashboard

- [ ] Use [DashboardFragment.loadToday](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) and [DashboardCards](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardCards.kt) to refresh today's totals after each successful write. Show distinct states for zero, loading, unavailable storage and failed requests.
- [ ] Make each card open its matching history. Keep local Preview visually distinct from Save. Add a clear chat entry point on Home and coordinate its destination with the integration developer.
- [ ] **Demo** · Edit a record, return Home and compare the totals with MySQL. Check an empty account, rotate the screen and open chat from Home.

### Chatbot

**Required under CA pp. 1–2** · The current [ChatController](backend/AndroidBackend/AndroidBackend/Controllers/ChatController.cs), [ChatService](backend/AndroidBackend/AndroidBackend/Services/ChatService.cs), [ChatDtos](backend/AndroidBackend/AndroidBackend/DTOs/ChatDtos.cs) and [FastAPI app](backend/AIService/main.py) are starting points. There is no working chat route yet.

- [ ] Agree a request and response with Android. Suggested flow is **Chat screen → protected .NET endpoint → AI service → .NET → reply bubble**. Keep provider keys on the server.
- [ ] Add a Kotlin XML chat screen with input, message history, progress, retry and a useful failure message. Connect it to navigation and the shared bearer helper.
- [ ] Write a wellness system prompt in [WellnessChat.txt](backend/AndroidBackend/AndroidBackend/Prompts/WellnessChat.txt) and actually send it through [PromptService](backend/AndroidBackend/AndroidBackend/Services/PromptService.cs). Prompt engineering alone meets the stated approach. RAG is an optional extension.
- [ ] Agree with the integration and user profile developer which replies or recommendations to retain. If saving them, use a migration, bind them to the signed-in user and verify isolation after logout.
- [ ] **Demo** · Ask a previously unseen question such as “I have 12 minutes indoors and no equipment. What could I do?” Change one constraint and ask again. Show a matching backend request ID and provider response status without secrets. Disable the provider briefly in a test environment and verify an honest error.

## 6. Agentic AI

**Selected advanced feature under CA pp. 5–7** · One agent is sufficient. Choose a goal, give the agent tools and let the result of one call influence what it does next. The example below uses sleep. Other goals and triggers are valid.

- [ ] Implement at least **one invocation mechanism**. A suggested Android action is **Analyse my sleep**. Route it through .NET and return the decision and action status to the phone.
- [ ] Offer at least **two retrieval tools** and **one action tool**. For example, read recent sleep, retrieve recent exercise and save a recommendation. Reuse the authenticated [record queries](backend/AndroidBackend/AndroidBackend/Controllers/RecordsController.cs). Agree storage with the chatbot owner.
- [ ] Let the agent decide which tool to invoke next, whether more information is needed and whether to act. A fixed sequence of three calls cannot show dynamic selection.
- [ ] Restrict tools to the signed-in user's authorised data. Require approval before changing goals or settings or creating reminders outside existing preferences. Give general wellness guidance only. Exclude diagnosis and prescriptions.
- [ ] **Demo A** · Use records meeting the supplied sleep target. Show the tool selection, result and decision to take no action.
- [ ] **Demo B** · Use records consistently below target. Show a different path, such as retrieving activity context and offering to save a recommendation. Verify the approved action in MySQL and demonstrate that declining it leaves data unchanged.

## 7. JWT security

**Ryan · selected advanced feature under CA pp. 2 and 5** · The existing [JWT validation](backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs), [session store](backend/AndroidBackend/AndroidBackend/Security/MySqlJwtSessions.cs), [TokenStorage](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/TokenStorage.kt) and [authorizedCall](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/ApiService.kt) already support authenticated use.

- [ ] Review each new create, delete, chat and agent endpoint. Require authentication and use the validated owner for database reads, writes and tool calls. Keep credentials and raw tokens out of logs, screenshots and Git.
- [ ] Run `python tests/check_jwt.py` for isolated checks. Separately test two real development accounts with MySQL. The script uses memory-only hosts.
- [ ] **Demo** · A missing or expired token gets 401. A signed-in USER gets 403 on the admin check and stays signed in. Logout revokes that session. The old token fails and an independent session remains usable.
- [ ] With Owen, verify failed logout and session restoration. With each record owner, test an attempted cross-account update and delete using disposable records.

## 8. Integration and user profile

**Developer to confirm** · Own the shared navigation, user profile editor and end-to-end integration. bbcares1 owns the dashboard that displays the profile card.

- [ ] Connect the shared [navigation graph](frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml) and [MainActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/MainActivity.kt) to the record screens, chatbot and agreed agent trigger. Check Back, rotation and keyboard use on a small screen.
- [ ] In [ProfileFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) and [the profile form](frontend/AndroidApp/app/src/main/res/layout/sheet_editor.xml), validate the name, height, weight and goals. Check the BMI display and the route to Account and sign out.
- [ ] Use [DashboardViewModel](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardViewModel.kt) to pass profile updates to Home. Verify that Save updates the greeting and goals, Cancel discards edits and switching accounts clears the previous profile.
- [ ] Agree with the agent developer on the goal source. Profiles and goals are currently local. If they stay local, let users provide their goal with the request.
- [ ] Own the [fresh MySQL setup](BACKEND.md#fresh-isolated-mysql-setup) check. Run EF migrations for `users`, `Records` and `Meals`, apply [jwt.sql](backend/AndroidBackend/database/jwt.sql) for `jwt_sessions` and apply any new team migrations in order.
- [ ] **Demo** · On a clean checkout, sign in, update a profile goal and confirm it appears on Home. Open a record, chat and the agent, then sign out and verify a second account starts with its own data.

## Final team check

**Before merging each feature** · Check the [Android conventions](FRONTEND.md#shared-design), [API contracts](BACKEND.md#api-reference) and [tests](OVERVIEW.md#tests). Give the reviewer a reproducible example, expected result and any setup changes. Work from the published `dv` and keep changes to shared files coordinated.

- [ ] **Every developer** · Attribute authors in all classes or methods, including co-authors where appropriate. Keep code readable, remove test secrets and update the relevant guide for changed routes or setup. Branch history alone does not satisfy the source attribution requirement.
- [ ] **Integration and user profile developer** · From a clean checkout and empty development schema, verify Android → .NET → MySQL → Android, then the chatbot and both agent paths. Test offline errors, empty history, invalid input, duplicate taps, account switching and a restart.
- [ ] **All eight** · Review the six criteria on p. 4 covering requirements, integration, code quality, user experience, system design and advanced features. Page 5 allocates 35 marks for features and 5 for peer evaluation. Keep a short record of contributions.
- [ ] **Video coordinator** · Record users exercising the integrated application. Aim for about 15 minutes. Suggested allocation is 2 minutes for login and JWT, 6 for CRUD and Home, 3 for chat, 3 for the two agent paths and 1 for logout and recap.
- [ ] **Submission owner** · Put the integrated source and demo video in **one ZIP named for the team's official name**. Verify the archive opens, builds and plays. Submit once to the Canvas **CA Submission Assignment** folder by **Saturday 9 January, 8:30 am**. Check the year, time zone and assigned Zoom slot in Canvas. The brief gives the date and time without a year or time zone (pp. 3–4).

**Source** · NUS–ISS, *Mobile Application Development Continuous Assessment Project — AI-Enabled Wellness Mobile App*, pp. 1–7. The feature count and deliverables come from the brief. Test cases and proposed implementation details help the team demonstrate them.
