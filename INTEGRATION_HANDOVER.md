# Initial integration handover

This file records the original integration. For current routes, setup and tests, use the [Android guide](FRONTEND.md), [backend guide](BACKEND.md) and [CA checklist](CA_CHECKLIST.md).

## Find your branch

[Remaining CA work by developer](CA_CHECKLIST.md) · [Project overview](OVERVIEW.md) · [Feature file map](#where-to-look) · [How to continue safely](#continue-from-the-published-dv-branch)

All eight team branches are listed individually below. The branch table records past contributions. For current assignments see [the developer checklist](CA_CHECKLIST.md#who-starts-where). A branch with no changes can still contain all the starter files.

| Your branch on GitHub | Tip checked | What reached local dv | Your handover |
|---|---|---|---|
| [owen](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/owen) | `ee3052e` | XML login and initial API through the newer login branch | [Owen · form](#owen) |
| [Owen_loginAndSignup](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/Owen_loginAndSignup) | `147fef8` | Database login, account model and migrations | [Owen · account](#owen_loginandsignup) |
| [ryan-jwt](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/ryan-jwt) | `fdf7baa` | Signed sessions, protected API, account and logout | [Ryan](#ryan-jwt) |
| [feature/dashboard](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/feature/dashboard) | `05268ac` | Original dv base, cards, navigation, profile and service scaffolds | [bbcares1](#featuredashboard) |
| [fan_retrieve](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/fan_retrieve) | `23b0b3c` | Five read routes, history sheets and data models | [Retrieval](#fan_retrieve) |
| [jia_update](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/jia_update) | `f3b3f06` | Starter tree. Jialu's changes are on v2 | [Jialu · original](#jia_update) |
| [jia_update_v2](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/jia_update_v2) | `9278545` | Three commits, 14 changed files covering Android, .NET and tests | [Jialu · edits](#jia_update_v2) |
| [feature/delete_junie](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/feature/delete_junie) | `f3b3f06` | Starter tree. No separate delete changes visible in this snapshot | [Junie](#featuredelete_junie) |

### owen

**Owen**, your original [login form](frontend/AndroidApp/app/src/main/res/layout/activity_login.xml), [LoginActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) and [LoginRepository](frontend/AndroidApp/app/src/main/java/com/example/androidapp/Login/LoginRepository.kt) are still the sign-in path. The original `Login/RetrofitClient.kt` joined [the shared client](frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/RetrofitClient.kt) so the login and records screens reach the same server. Start with `performLogin`. Check a blank form, an incorrect password and the transition to Home. Keep View Binding IDs in sync with the form. Continue in the newer account code below.

### Owen_loginAndSignup

**Owen**, follow [LoginController.Login](backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) → [AuthService.LoginAsync](backend/AndroidBackend/AndroidBackend/Services/AuthService.cs) → [User](backend/AndroidBackend/AndroidBackend/Models/User.cs). Your account number and password hash checks run before Ryan issues a token. Both login URLs share this handler. Check an existing database account and an incorrect password. A successful login should return the same user ID used by the records API. Coordinate any new fields with the token and profile owners. The published implementation ends at login, so registration remains open.

### ryan-jwt

**Ryan**, your original security screen is [AccountActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/AccountActivity.kt) under **Profile → Account and sign out**. MainActivity hosts Home. Your [bearer helper](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/ApiService.kt), [encrypted storage](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/TokenStorage.kt), [validation](backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs) and [session table](backend/AndroidBackend/database/jwt.sql) connect the shared login to the feature endpoints. Run `python tests/check_jwt.py`. Check that a USER gets 403 on the admin route and stays signed in, then log out and verify the old token gets 401. Use the shared [Android profile](BACKEND.md#start-the-api) to run the backend.

### feature/dashboard

**bbcares1**, you own [chatbot and dashboard](CA_CHECKLIST.md#5-chatbot-and-dashboard). [MainActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/MainActivity.kt) still owns the [navigation graph](frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml). [DashboardFragment.loadToday](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) reads the signed-in user's lists and sends today's totals to [DashboardViewModel](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardViewModel.kt). Preview and profile edits stay local. Test card → filtered list → edit → Home, then rotate the device. Coordinate refresh with the record developers and the profile card with the [integration and user profile developer](#8-integration-and-user-profile). The [FastAPI entry point](backend/AIService/main.py) is available for chatbot work.

### fan_retrieve

**Retrieval contributor (f11620196-cell)**, your [history sheets](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) use `loadHistory` and `applyFilters`. [WellnessRepository](frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/WellnessRepository.kt) calls [RecordsController](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/backend/AndroidBackend/AndroidBackend/Controllers/RecordsController.cs) for sleep and exercise and [MealsController](backend/AndroidBackend/AndroidBackend/Controllers/MealsController.cs) for nutrition. Both controllers now use the account ID from the token. Your shared WellnessRecord model and GetRecord detail action remain in the integrated backend. Your standalone API project was folded into the shared host. Its template weather endpoints and development OpenAPI page were retired. Test both accounts, date sorting, search and each category's detail route. Keep IDs stable for Jialu's editor.

### jia_update

**Jialu**, your original branch points to the shared starting commit. Your [three update commits](https://github.com/bbcares1/Moblie-CA-Pioneer6/compare/jia_update...jia_update_v2) are on the v2 branch below. Both branch tips are already in the local integration. Check for any unpublished edits before starting from the published baseline. Replaying the three existing commits would duplicate the work.

### jia_update_v2

**Jialu**, your [UpdateActivity.validateAndUpdate](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/frontend/AndroidApp/app/src/main/java/com/example/androidapp/UpdateActivity.kt) (`614063d`) still runs the date picker and validation. [UpdateRepository.save](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/UpdateRepository.kt) and [UpdateApiService](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/UpdateApiService.kt) (`9278545`) send the selected ID, the bearer token and your typed request. [UpdateController](backend/AndroidBackend/AndroidBackend/Controllers/UpdateController.cs) → [UpdateService](backend/AndroidBackend/AndroidBackend/Services/UpdateService.cs) (`9c786a2`) apply the change to the signed-in owner's row. Ten files were adapted in place and three retained as-is. The fourteenth, `Data/UpdateDbContext.cs`, is represented by the [shared context](backend/AndroidBackend/AndroidBackend/Data/WellnessDbContext.cs) and the [record](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/backend/AndroidBackend/AndroidBackend/Models/WellnessRecord.cs) and [meal](backend/AndroidBackend/AndroidBackend/Models/Meal.cs) models. Run [UpdateRepositoryTest](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/frontend/AndroidApp/app/src/test/java/com/example/androidapp/UpdateRepositoryTest.kt), edit each type and reopen the list. Agree on the shared record date with the category owners.

### feature/delete_junie

**Junie**, I checked the [published branch](https://github.com/bbcares1/Moblie-CA-Pioneer6/tree/feature/delete_junie) directly. Its tip and file tree match `f3b3f06`. There were zero additional commits and zero file changes relative to that starting point. The existing `Deleted` filter came from retrieval. It does not remove data. There is no separate deletion endpoint or Android delete action to merge from this snapshot.

If you have code locally, run these read-only checks from your own clone before moving to the new baseline. A different current branch may explain why the published branch lacks the changes.

```powershell
git status -sb
git branch -vv
git remote -v
git log --oneline origin/feature/delete_junie..HEAD
git diff --stat origin/feature/delete_junie
```

Keep unpublished work on its current branch. Commit intended files there and share the branch name or commit link once published. If your code uses the old retrieval project, compare it with [RecordsController](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/backend/AndroidBackend/AndroidBackend/Controllers/RecordsController.cs), [MealsController](backend/AndroidBackend/AndroidBackend/Controllers/MealsController.cs) and [the history rows](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheets.kt). Coordinate how a shared sleep/exercise row and meals should be handled before wiring deletion. After integration, check that removing one category keeps the other intact and a second user cannot remove the first user's entries.

### Other developer handovers

**Agent developer**, [start with the tool and approval decisions](#6-agentic-ai). Agree with bbcares1 on chat integration and with the profile developer on how the agent receives goals.

**Integration and user profile developer**, [start with shared navigation and the profile form](#8-integration-and-user-profile). Coordinate the Home handoff with bbcares1. The developer's name is still to be confirmed.

## Where to look

| Short path | Root in the repository |
|---|---|
| K | [Android Kotlin package](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/frontend/AndroidApp/app/src/main/java/com/example/androidapp) |
| R | [Android resources](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/frontend/AndroidApp/app/src/main/res) |
| B | [Shared .NET application](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/backend/AndroidBackend/AndroidBackend) |
| F | Former `backend/WellnessRetrieveAPI`, available in `23b0b3c` |
| AI | [FastAPI service](https://github.com/bbcares1/Moblie-CA-Pioneer6/blob/0f90b8d05e1a53814bea97d95a9614365eaa7cb3/backend/AIService) |

## 1. Login and logout

**yxhzg / Owen and Ryan** · `Owen_loginAndSignup` 147fef8, `owen` ee3052e, `ryan-jwt` fdf7baa.

| Original file or method | Integrated location | Action and reason |
|---|---|---|
| K/LoginActivity.kt and R/layout/activity_login.xml | Same paths | Retained the form, visibility toggle, validation and performLogin. A successful response now stores the JWT and opens Home. |
| K/Login/LoginRepository.kt, LoginApiService.kt, K/model/LoginRequest.kt and LoginResponse.kt | Same paths | Retained the accountNumber contract, added a token to the response. Removed logging of account identifiers. |
| K/Login/RetrofitClient.kt | K/api/RetrofitClient.kt | One base URL and client for login, JWT and records. |
| B/Controllers/AccountController.Login and empty AuthController | B/Controllers/LoginController.cs, Login | One handler serves both login URLs. The latest account branch had already retired CheckController. Use the authenticated /api/auth/me route to check identity. |
| B/Services/AuthService.LoginAsync and Models/User.cs | Same paths | Verify the database hash before issuing the JWT. The account user ID is the owner ID. |

**Continue here.** Keep account lookup in AuthService. Test a real development account, invalid credentials and sign-out. The branch title includes signup, but its controller only supplied login. Registration remains open. Coordinate the account/profile ID with the JWT owner.

## 2. Sleep records

**Retrieval by f11620196-cell · 23b0b3c. Updates by jia51888 · 614063d, 9c786a2 and 9278545.**

| Original | Integrated | Action and reason |
|---|---|---|
| F/Controllers/RecordsController.GetSleepRecords, F/DTOs/SleepRecordDto.cs | B/Controllers/RecordsController.cs and B/DTOs/SleepRecordDto.cs | Moved the projection, date order and deletion filter. Ownership now comes from the token. |
| K/repository/WellnessRepository.getSleepRecords and K/dashboard/DashboardSheets.kt | Same paths, reached through RecordsFragment with category sleep | Retained list and daily goals. Dropped the client profile argument. |
| K/UpdateActivity.kt, K/model/UpdateRecordDto.Sleep, B/Controllers/UpdateController.Sleep | Same paths, then B/Services/UpdateService.UpdateSleepAsync | Row tap passes the real ID and opens the existing form. Update uses the shared context. |

**Continue here.** Start from the Sleep card, edit an existing row and refresh. Check 0–24 hours and that another user's entry stays invisible. Creation and deletion still need work. Agree date handling with the exercise owner before changing the shared model.

## 3. Nutrition records

**Retrieval by f11620196-cell · 23b0b3c. Updates by jia51888 · 9278545 and its parents.**

| Original | Integrated | Action and reason |
|---|---|---|
| F/Controllers/MealsController, F/Models/Meal.cs, F/DTOs/MealDto.cs | B/Controllers, B/Models and B/DTOs with the same filenames | Kept GetMeals and GetMeal. Added verified ownership to list and detail. |
| K/dashboard/DashboardSheets.bindMealHistory and K/model/Meal.kt | Same paths, reached through MealsFragment | Kept date grouping, search, calories and goal comparison. |
| K/UpdateActivity.kt and B/Services/UpdateService.UpdateMealAsync | Same paths via UpdateController.Meal | Selected meal ID, name, calories and date flow to PUT /api/meals/{id}. |

**Continue here.** Select Nutrition or Meals, filter by food, update the calories and reopen the day. Plan create/delete with the database owner. Meals currently has no Deleted flag. No photo analysis is wired in.

## 4. Exercise records

**Retrieval by f11620196-cell · 23b0b3c. Updates by jia51888 · 9278545 and its parents.**

| Original | Integrated | Action and reason |
|---|---|---|
| F/Controllers/RecordsController.GetExerciseRecords and F/DTOs/ExerciseRecordDto.cs | B/Controllers/RecordsController.cs and B/DTOs/ExerciseRecordDto.cs | Moved query and projection, filtered by verified owner. |
| K/api/WellnessApiService, K/repository/WellnessRepository and K/dashboard/DashboardSheetFragments.kt | Same paths, RecordsFragment with category exercise | Preserved search, sorting and date filters. Both lists share the Records tab. |
| K/model/UpdateRecordDto.Exercise and B/Services/UpdateService.UpdateExerciseAsync | Same paths via UpdateController.Exercise | Reused the form and required an activity plus positive duration. |

**Continue here.** Select Exercise, change the activity or minutes, then compare History and Home. A combined row shares its date with Sleep. Agree the creation and deletion behaviour before adding either operation.

## 5. Chatbot and dashboard

**bbcares1** owns the chatbot and dashboard. The original `feature/dashboard` work (ea64cc0 and 05268ac) included the profile UI and navigation. Retrieval sheets came from `fan_retrieve` 23b0b3c. The [integration and user profile developer](#8-integration-and-user-profile) now coordinates navigation and profile changes.

### Dashboard

| Original | Integrated | Action and reason |
|---|---|---|
| K/MainActivity.kt, R/layout/activity_main.xml and R/navigation/dashboard_graph.xml | Same paths | The dashboard NavHost and bottom navigation own Home. JWT checks moved out of the landing screen. |
| K/dashboard/DashboardFragment, DashboardCards, DashboardViewModel and DashboardData | Same directory | Replaced sampleWeek and assumed personal measurements with authenticated identity, missing-value dashes and today's saved totals. Preserved goal defaults, BMI and local preview. |
| K/dashboard/DashboardSheetFragments.kt and DashboardSheets.kt | Same paths | Combined profile and preview editors with the retrieval branch's history and the update branch's activity result. |
| R/layout/sheet_editor.xml, sheet_history.xml, row_history.xml | Same paths | Account link in Profile, searchable history and tappable records. Shared colours and dimensions retain compact and tall variants. |

**Continue here.** Verify each card link and today's totals after record changes. Coordinate the profile display with the editor owner. Add an entry point to chat on Home.

### Chatbot

**bbcares1** contributed the scaffold in 05268ac. A working chat route and Android chat destination remain open.

| Original | Integrated | Action and reason |
|---|---|---|
| AI/main.py and AI/requirements.txt | Same paths | Retained FastAPI entry point. No chat endpoint, model or response simulation was added. |
| B/Controllers/ChatController.cs, DTOs/ChatDtos.cs, Services/ChatService.cs, PromptService.cs and Prompts/WellnessChat.txt | Same paths | Kept planned .NET boundaries and named HTTP clients without requiring an AI process at startup. |

**Continue here.** Agree on the request, response, prompt or RAG approach and authenticated chat history. Verify an actual model call when implemented. For now the imported Python app has an empty path list. There is no Android chat destination yet.

## 6. Agentic AI

**No distinct agent implementation or verifiable contributor in this snapshot.** No agent file was removed or renamed. The existing AI scaffold above is the shared starting point.

**Continue here.** Coordinate with chat and the three record owners. The CA calls for at least two retrieval tools, an action, two decision paths, an invocation mode and approval controls. Agree the owner-scoped API contract and confirm actions before adding them. There is no runnable agent test yet.

## 7. JWT authentication and security

**Ryan · ryan-jwt fdf7baa**, including earlier JWT work 0b724ee. Account handoff from yxhzg.

| Original | Integrated | Action and reason |
|---|---|---|
| JWT branch K/MainActivity.kt and R/layout/activity_main.xml | K/AccountActivity.kt and R/layout/activity_account.xml | Retained loadProfile, checkAdmin and logout. Moved to Profile so the dashboard can remain the launcher destination after login. |
| K/jwt/ApiService.kt and Models.kt | Same files for profile, admin and logout. Login moved to K/Login and K/model | One login contract and one reusable authorizedCall. Session clearing returns to LoginActivity. |
| K/jwt/TokenStorage.kt, B/Security and B/Services/JwtService.cs | Same paths | Retained Keystore encryption, signature and session validation, role checks, owner claims and revocation. |
| In-memory users in JWT AuthService | B/Services/DemoAccounts.cs | Isolated temporary accounts from real MySQL identities. Startup with a database never substitutes a demo identity. |
| JWT.md and backend/README.md | FRONTEND.md and BACKEND.md | Consolidated run instructions and replaced obsolete statements about empty controllers and absent migrations. |

**Continue here.** Run `python tests/check_jwt.py`. Test owner isolation and revocation in MySQL mode. Confirm the production role policy before assigning elevated roles. All database accounts currently have USER privileges.

## 8. Integration and user profile

**Developer to confirm** · Continue from the shared files below. The original dashboard branch supplied the starting profile UI. See the [integration checklist](CA_CHECKLIST.md#8-integration-and-user-profile) for verification steps.

| Area | Start here | Coordinate with |
|---|---|---|
| Shared navigation | K/MainActivity.kt, R/navigation/dashboard_graph.xml and R/menu/dashboard_navigation.xml | bbcares1 owns the Home and chat screens. Agree on the profile, record and agent destinations with each developer. |
| User profile | K/dashboard/DashboardSheetFragments.kt (ProfileFragment), DashboardSheets.kt and R/layout/sheet_editor.xml | Update profile fields and goals through DashboardViewModel. Ask bbcares1 to verify how Home displays them. |
| Account and goals | K/AccountActivity.kt and K/dashboard/DashboardData.kt | Owen and Ryan handle sign-in and session changes. Agree how the agent will receive the current goal. |
| Integration checks | [MySQL setup](BACKEND.md#fresh-isolated-mysql-setup) and [Android tests](FRONTEND.md#verify-a-change) | Coordinate migrations and test all features together on a clean checkout. |

## 9. Shared infrastructure and conflict decisions

| Conflict or overlap | Resolution |
|---|---|
| Multiple .NET hosts, Program.cs and project references | One AndroidBackend. Removed standalone WeatherForecast boilerplate, launch settings and the separate retrieval host after moving its queries. Kept .NET 10, the compatible MySQL EF provider and the JWT package references. |
| F/Data/WellnessDbContext, B/Data/UpdateDbContext and account context | One B/Data/WellnessDbContext. Reused Users, Records and Meals. Preserved the account migration chain, added IntegrateWellnessRecords, retained database/jwt.sql. The old independent InitialCreate remains in Git history. |
| Date mapping and identifiers | EF now converts DateOnly for the MySQL provider. The integrated migration restores UserId auto-increment. No existing group DB was upgraded. |
| AndroidManifest.xml, Gradle and libraries | Login launches the app. Main, Account and Update are internal. Reconciled navigation, Material, Retrofit, test libraries, View Binding and API URL. Removed Compose dependencies and the daemon selector that chose an incomplete JRE. Use a full JDK. |
| OneDrive build failures | Synced generated files occasionally stopped Gradle from reading BuildConfig.java. For Windows OneDrive checkouts, app/build.gradle.kts sets a local output directory per checkout. See [build instructions](FRONTEND.md#verify-a-change). |
| Overlapping design resources | Retained dashboard styles and both device sizes, merged history and account strings, and set a blue palette. Shared strings, form validation and edit results remain in their feature files. |
| Git ignores and local configuration | Merged ignore rules. No personal connection strings, local SDK files, database files or compiled apps belong in the shared baseline. |

### Published commits checked against local dv

| Branch at inspection | Tip | Where the work went |
|---|---|---|
| feature/dashboard | 05268ac | Original dv base. See 5, 8 and 9. |
| dv | 3d9387f | Published [CA checklist](CA_CHECKLIST.md) for the f7638a1 application baseline. |
| main | 4ee24ad | Already includes the dashboard merge. Included through the account ancestry. No direct changes to main. |
| owen | ee3052e | Superseded by the account branch below. See 1. |
| Owen_loginAndSignup | 147fef8 | Includes 711016f and ee3052e. Account form, API and migrations in 1 and 9. |
| ryan-jwt | fdf7baa | Login, token and protected account in 1 and 7. |
| fan_retrieve | 23b0b3c | Android history, DTOs and queries distributed across 2–5. |
| jia_update_v2 | 9278545 | Android activity and tests, PUT endpoints and repository in 2–4. |
| jia_update | f3b3f06 | Base only. Use v2. |
| feature/delete_junie | f3b3f06 | No feature-specific delta in the fetched branch. No deletion operation was added. Coordinate with category owners. |

A fresh fetch and a comparison against GitHub verified all ten branch tips, including main and dv. Each had **zero commits missing** from local dv. The eight team branches include two for Owen and two for Jialu. A branch name alone cannot establish eight distinct authors. The file maps above also cover code that was moved or combined during integration.

Pull request heads checked through Git refs were #1 5f7b677, #2 ee3052e, #3 fdf7baa and #4 05268ac. They were already represented in the branch histories. No separate develop head was present.

### Local change log

| Commit | Change |
|---|---|
| 147fef8 | Fast-forwarded the existing dv base through the latest account history. |
| fd9c16f | Merged JWT while keeping dashboard navigation. |
| 33a5d02 | Merged retrieval and the expanded history sheets. |
| cf27bbb | Merged update APIs, Android editor and tests. |
| 2e7e755 | Consolidated API, authentication, MySQL model, migration and demo modes. |
| 8cf87cd | Connected the Android flows, session handling, theme and Android tests. |
| fa13d17 | Aligned credits with contributor history and cleaned Gradle formatting. |
| 21deb51 | Added frontend, backend and eight feature handovers with run and test instructions. |
| da32f81 | Kept Android build output outside Windows OneDrive sync. |
| c20b923 | Replaced the Windows launcher with the Android launch profile and separate VS Code tasks for the API and device. |
| f7638a1 | Published the integrated source with its project overview and eight branch handovers. |

### Test evidence

- Rechecked after removing the Windows batch launcher. Plain `dotnet run` started the Android profile on port 5288. Tested both login routes and revocation. The named profile passed the fresh MySQL setup, two-account API checks, Android sign-in and all seven device tests on an isolated emulator. Forward the device port separately as described in [FRONTEND.md](FRONTEND.md#run-the-app).
- Restored and built the .NET solution. A fresh local MySQL 8.0.46 test instance ran the account migrations, integration migration and JWT table script. Confirmed auto-increment, created two isolated test accounts and verified independent ownership.
- Checked both sign-in routes, invalid credentials, missing or expired JWTs, USER and ADMIN checks, logout, no-database responses, two sessions and two accounts. GET list/detail checks excluded other owners and deleted records. Each category passed 400, 401, 404 and successful read/update cases.
- Synced Android Studio. Built debug and test APKs, compiled release Kotlin, passed 11 JVM tests and 7 instrumentation tests. Lint finished with 0 errors and 15 warnings covering dependency versions, plural suggestions and numeric formatting.
- After changing the Windows build directory, two consecutive runs of the debug APK, test APK, JVM tests, release Kotlin and lint tasks succeeded. Both APK paths were verified. The device tests below ran before this output-only change.
- In a Pixel 9 emulator, signed in and edited three test entries. Confirmed 7 hours, 42 minutes and 640 kcal in history, on Home and directly in MySQL. Checked filters, Back, session restoration, profile, a 403, logout and a cold restart. Also checked a 360 × 640 dp viewport.
- The local Python environment imported the FastAPI application and exposed no business routes. The pinned Python environment, a physical phone, deployment and actual model calls were not verified.

### Verify any later branch updates

Run from local dv. Review any lines printed by the last two commands before calling a newer snapshot integrated. A clean history check proves commit coverage. Inspect changed functions separately when resolving merge conflicts.

```powershell
git fetch origin
git branch -r --no-merged dv
git log --oneline dv..origin/feature/delete_junie
```

### Team decisions still open

- [ ] Confirm the sleep, nutrition, exercise, agent and integration/user profile developers. Verify authorship before submission.
- [ ] Agree how to treat a combined sleep/exercise record when editing the date or deleting one category.
- [ ] Choose a migration plan for existing personal schemas before importing any real data.
- [ ] Decide profile and goal persistence, registration, and account role policy.
- [ ] Agree on chatbot contracts, agent approval flow and the final demo scenarios.
- [ ] Track eight CA capabilities separately from coding ownership. CRUD counts once per operation across all categories.

## Continue from the published dv branch

Run `git status` first. Keep unpublished work on your own branch. Commit selected files there or stash including untracked files if appropriate. Do not use reset or overwrite local work. Fetch, then start a new branch from the published baseline.

```powershell
git fetch origin
git switch -c my-feature-next origin/dv
```

Use a unique name. If you already have unpublished commits, inspect `git log --oneline origin/dv..your-existing-branch` before deciding which to carry over. Cherry-pick only the specific unpublished commits needed on your new branch. If using a stash, inspect it first and apply it on the intended branch. Verify your files and tests before deleting any stash. Ask for review through a pull request into dv. The integrated baseline was published at `f7638a1`. Fetch before branching to include subsequent team changes.
