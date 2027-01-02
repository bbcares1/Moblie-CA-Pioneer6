# Pioneer6 · CA checklist by developer

**Start with your role** · [Login](#1-login-and-logout) · [Sleep](#2-sleep) · [Nutrition](#3-nutrition) · [Exercise](#4-exercise) · [Chatbot and dashboard](#5-chatbot-and-dashboard) · [Agent](#6-agentic-ai) · [JWT](#7-jwt-security) · [Integration and user profile](#8-integration-and-user-profile)

[Run the app](README.md#run-locally) · [MySQL setup](BACKEND.md#fresh-isolated-mysql-setup) · [File map](OVERVIEW.md) · [Submission](#final-team-check)

Track current work in [the team issues](https://github.com/bbcares1/Moblie-CA-Pioneer6/issues). Use this checklist for the integrated Android build.

## What counts towards the CA

The app covers the eight feature areas below. Recheck them on the same build before recording.

| CA feature | Implementation | Result to show | Lead |
|---|---|---|---|
| Login and logout | Working | Change accounts without exposing the previous user's data | [Login](#1-login-and-logout) |
| Create | Records and Log record | Enter data on Android and retrieve it after restart | [Record developers](#shared-record-work) |
| Retrieve | Working | Show current and historical entries from MySQL | [Records](#shared-record-work) and [Home](#5-chatbot-and-dashboard) |
| Update | Working | Edit a saved entry and verify the changed total | [Record developers](#shared-record-work) |
| Delete | Records | Remove an owned entry and verify it stays absent | [Record developers](#shared-record-work) |
| Chatbot | OpenRouter | Ask a question about today and follow up about yesterday | [bbcares1](#5-chatbot-and-dashboard) |
| Agentic AI | Goal review | Show a suggestion and a case with no action | [Imran](#6-agentic-ai) |
| JWT security | Working | Show protected access, expiry and logout revocation | [JWT](#7-jwt-security) |

**How to read the brief** · The *Mobile Application Development CA* brief, pp. 1–3, requires an integrated solution with at least one feature per member. Login and logout count together. Each CRUD operation counts once across all record types. The chatbot brings the mandatory set to six. JWT and agentic AI are optional in the brief, and each counts once. This eight-person plan uses both to reach eight. Dashboard and profile work support the integrated features. The table on p. 3 gives them no separate count.

**Team choices** · The three-category split, blue XML screens, View Binding, proposed routes, test values and demo order below are implementation choices. Signup, durable profile settings, photo analysis and screen-time tracking are outside the required list. Prioritise the eight planned features.

## Who starts where

Check your feature against the same version of `dv` as the other team members.

| Area | Developer | First coordination step |
|---|---|---|
| [Login and logout](#1-login-and-logout) | Owen | Agree with Ryan how expired sessions return to login. |
| [Sleep](#2-sleep) | Jialu | Check the daily limit in both entry points. |
| [Nutrition](#3-nutrition) | Junie | Check meal photos, deletion and shared logging. |
| [Exercise](#4-exercise) | Hongfan | Check that a shared log creates one activity. |
| [Chatbot and dashboard](#5-chatbot-and-dashboard) | Martin | Compare Home totals with a chat reply. |
| [Agent and integration](#6-agentic-ai) | Imran | Verify the shared AI service, tools and proposal approval. |
| [JWT](#7-jwt-security) | Ryan | Check new protected routes with each developer. |
| [User profile](#8-integration-and-user-profile) | Michael | Check saved goals and editor state on rotation. |

**Shared records** · Check migrations together on an empty schema before testing with saved data.

## 1. Login and logout

**Owen** · Verify the existing flow. [LoginActivity.performLogin](frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) → [LoginRepository](frontend/AndroidApp/app/src/main/java/com/example/androidapp/Login/LoginRepository.kt) → [LoginController](backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) → [AuthService.LoginAsync](backend/AndroidBackend/AndroidBackend/Services/AuthService.cs). [AccountActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/AccountActivity.kt) handles logout with Ryan's session code.

- [ ] Use two **MySQL** test accounts. Check blank input, wrong password, unavailable backend and successful login. Preserve a clear error and allow retry.
- [ ] Sign out at **Profile → Account and sign out → Log out**. Verify Back and a cold restart cannot reopen Home. Check the device-only warning when the server cannot confirm logout.
- [ ] With bbcares1 and the integration and user profile developer, sign in as the second user. Confirm the first user's records, profile draft and any saved conversations disappear.

**Demo** · Show one failed login, a successful login, logout and the second account.

## Shared record work

Use **Records** to add, edit or delete an individual entry. **Home → Log record** saves the supplied values together. Check both paths against the same account and date.

| Category | GET and POST | POST fields | PUT and DELETE |
|---|---|---|---|
| Sleep | `/api/sleep` | `date, sleepHours`, optional notes | `/api/sleep/{id}` |
| Nutrition | `/api/meals` | `date, calories`, optional name, type, notes and photo | `/api/meals/{id}` |
| Exercise | `/api/exercise` | `date, exerciseMinutes`, optional activity and notes | `/api/exercise/{id}` |

GET reads each list and POST creates a record. Use the record ID for PUT and DELETE. Dates use `yyyy-MM-dd`.

- [ ] Save one combined entry in **Log record**. Check that Home and each corresponding history agree.
- [ ] Submit two 800-minute exercise entries at the same time for an empty day. Exactly one should be saved. Repeat with one request sent through Log record.
- [ ] Check that a rejected combined entry leaves every total unchanged.
- [ ] **Each owner with Ryan** · Verify a second user cannot read, edit or delete the first user's row by ID. Confirm an unauthorised attempt leaves the row unchanged.

## 2. Sleep

**Start here** · `SleepEditor` → `SleepController` → `SleepService`.

- [ ] Add sleep from Android with only a date and sleep hours. Keep the existing 0–24 range and support decimals. Reject a missing value and 25 hours.
- [ ] Confirm deletion of a sleep-only entry. For a combined entry, verify the exercise minutes and activity survive.
- [ ] **Demo** · Enter 7.5 hours → restart → find the entry by date → edit to 8 → delete → refresh. Check the change in the sleep total at each step. Move a second sleep entry to yesterday and verify it stays out of today's total.

## 3. Nutrition

**Start here** · `MealFormFragment` → `MealsController` and `UpdateController`.

- [ ] Save a meal with calories alone. Reject 0 and negative calories, and allow several meals on one day.
- [ ] Check that cancelling deletion keeps the meal and confirming deletion removes it.
- [ ] **Demo** · Log meals at 300 and 500 kcal. Change 500 to 550 and check that the total reaches 850. Delete the first meal and check that 550 remains.

## 4. Exercise

**Start here** · `ExerciseEditor` → `ExerciseController` → `ExerciseService`.

- [ ] Enter whole minutes. Confirm that an exercise entry can be logged without sleep and that the daily total cannot exceed 1,440 minutes.
- [ ] Delete a single activity and confirm the other categories are unchanged.
- [ ] **Demo** · Log a 20-minute walk and a 15-minute cycle → verify 35 minutes → change cycling to 25 → verify 45 → cancel deletion once → delete the walk → reopen and verify 25.

## 5. Chatbot and dashboard

**Martin** · Check today's totals, the saved profile and the AI tab on the same account.

### Dashboard

- [ ] Use [DashboardFragment.loadToday](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) and [DashboardCards](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardCards.kt) to refresh today's totals after each successful write. Show distinct states for zero, loading, unavailable storage and failed requests.
- [ ] Tap each card to open its matching history. Use **Log record** to add only the fields you supply.
- [ ] **Demo** · Edit a record, return Home and compare the totals with MySQL. Check an empty account, rotate the screen and open chat from Home.

### Chatbot

[Set up OpenRouter](BACKEND.md#run-the-wellness-agent) once for chat and goal review. Keep keys on the server and use fictional test accounts.

- [ ] Ask about today's exercise from the AI tab. Compare the reply with Home, then ask about yesterday.
- [ ] Check rotation, switching tabs, a failed request and Retry.
- [ ] Check that the [wellness prompt](backend/AndroidBackend/AndroidBackend/Prompts/WellnessChat.txt) distinguishes missing data from zero.
- [ ] Sign out and verify that a second user cannot see the first user's conversation or saved suggestions.
- [ ] **Demo** · Ask a previously unseen question such as “I have 12 minutes indoors and no equipment. What could I do?” Change one constraint and ask again. Show a matching backend request ID and provider response status without secrets. Disable the provider briefly in a test environment and verify an honest error.

## 6. Agentic AI

**Imran** · [AgentService](backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) runs the tools requested by the model. The signed-in user makes the final save decision.

- [ ] Open **AI → Analyse my wellness** and compare the targets with Home.
- [ ] Check goal, sleep and exercise lookups. When a goal is missed, check whether the agent asks for a longer period.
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

**Michael and Imran** · Verify that Home, the editor, Chat and goal review use the same saved goals.

- [ ] Connect the shared [navigation graph](frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml) and [MainActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/MainActivity.kt) to the record screens, chatbot and agreed agent trigger. Check Back, rotation and keyboard use on a small screen.
- [ ] Open Profile on a slow connection. Check that inputs are disabled until the current profile is ready. Verify that only one save is submitted when tapping twice.
- [ ] Use [DashboardViewModel](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardViewModel.kt) to pass profile updates to Home. Verify that Save updates the greeting and goals, Cancel discards edits and switching accounts clears the previous profile.
- [ ] Save a goal, restart the app and confirm the goal in Home, Chat and goal review.
- [ ] Use a fresh MySQL schema for an integration run, including [the separate session table](backend/AndroidBackend/database/jwt.sql). Check the [upgrade warning](BACKEND.md#existing-databases) before using an older database.
- [ ] **Demo** · On a clean checkout, sign in, update a profile goal and confirm it appears on Home. Open a record, chat and the agent, then sign out and verify a second account starts with its own data.

## Final team check

**Before merging each feature** · Check the [Android conventions](FRONTEND.md#shared-design), [API contracts](BACKEND.md#api-reference) and [tests](OVERVIEW.md#tests). Give the reviewer a reproducible example, expected result and any setup changes. Work from the published `dv` and keep changes to shared files coordinated.

- [ ] **Every developer** · Attribute authors in all classes or methods, including co-authors where appropriate. Keep code readable, remove test secrets and update the relevant guide for changed routes or setup. Branch history alone does not satisfy the source attribution requirement.
- [ ] **Integration and user profile developer** · From a clean checkout and empty development schema, verify Android → .NET → MySQL → Android, then the chatbot and both agent paths. Test offline errors, empty history, invalid input, duplicate taps, account switching and a restart.
- [ ] **All eight** · Review the six criteria on p. 4 covering requirements, integration, code quality, user experience, system design and advanced features. Page 5 allocates 35 marks for features and 5 for peer evaluation. Keep a short record of contributions.
- [ ] **Video** · Each person records their feature from the user's perspective. Send short clips to Ryan for a combined demo of about 15 minutes or less.
- [ ] **Submission** · Include the source, AI usage statement and video. Verify the team ZIP builds and the video plays. Submit once to Canvas before Saturday 9 January at 8:30 am.

**Source** · NUS–ISS, *Mobile Application Development Continuous Assessment Project — AI-Enabled Wellness Mobile App*, pp. 1–7. The feature count and deliverables come from the brief. Test cases and proposed implementation details help the team demonstrate them.
