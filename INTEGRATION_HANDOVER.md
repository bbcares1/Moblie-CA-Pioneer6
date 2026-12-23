# Team handover · dv

**Temporary document.** Remove it and its README link once all eight owners can locate and test their work. [Android conventions](FRONTEND.md) and [backend contracts](BACKEND.md) stay in the repository.

The eight sections below are areas of responsibility. Names credit commits, not unconfirmed future assignments. Some members have no distinct source changes in the fetched branches. Keep class or method credits current as you work.

## Where to look

| Short path | Root in the repository |
|---|---|
| K | [Android Kotlin package](frontend/AndroidApp/app/src/main/java/com/example/androidapp) |
| R | [Android resources](frontend/AndroidApp/app/src/main/res) |
| B | [Shared .NET application](backend/AndroidBackend/AndroidBackend) |
| F | Former `backend/WellnessRetrieveAPI`, available in `23b0b3c` |
| AI | [FastAPI service](backend/AIService) |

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

## 5. Dashboard, integration and user profile

**bbcares1** · `feature/dashboard` ea64cc0 and 05268ac, also the starting `dv`. Retrieval sheets from `fan_retrieve` 23b0b3c.

| Original | Integrated | Action and reason |
|---|---|---|
| K/MainActivity.kt, R/layout/activity_main.xml and R/navigation/dashboard_graph.xml | Same paths | The dashboard NavHost and bottom navigation own Home. JWT checks moved out of the landing screen. |
| K/dashboard/DashboardFragment, DashboardCards, DashboardViewModel and DashboardData | Same directory | Replaced sampleWeek and assumed personal measurements with authenticated identity, missing-value dashes and today's saved totals. Preserved goal defaults, BMI and local preview. |
| K/dashboard/DashboardSheetFragments.kt and DashboardSheets.kt | Same paths | Combined profile and preview editors with the retrieval branch's history and the update branch's activity result. |
| R/layout/sheet_editor.xml, sheet_history.xml, row_history.xml | Same paths | Account link in Profile, searchable history and tappable records. Shared colours and dimensions retain compact and tall variants. |

**Continue here.** Test rotation, Back, editing a profile, all card links and logout. Profile and goals are session-local. Preview never writes to MySQL. Account and sign out opens the authenticated identity. Decide whether to persist profile/goals and how to refresh the dashboard after adding future features.

## 6. Chatbot

**Scaffold by bbcares1 · 05268ac.** No independently implemented chatbot branch was available in this snapshot.

| Original | Integrated | Action and reason |
|---|---|---|
| AI/main.py and AI/requirements.txt | Same paths | Retained FastAPI entry point. No chat endpoint, model or response simulation was added. |
| B/Controllers/ChatController.cs, DTOs/ChatDtos.cs, Services/ChatService.cs, PromptService.cs and Prompts/WellnessChat.txt | Same paths | Kept planned .NET boundaries and named HTTP clients without requiring an AI process at startup. |

**Continue here.** Agree on the request, response, prompt or RAG approach and authenticated chat history. Verify an actual model call when implemented. For now the imported Python app has an empty path list. There is no Android chat destination yet.

## 7. Agentic AI

**No distinct agent implementation or verifiable contributor in this snapshot.** No agent file was removed or renamed. The existing AI scaffold above is the shared starting point.

**Continue here.** Coordinate with chat and the three record owners. The CA calls for at least two retrieval tools, an action, two decision paths, an invocation mode and approval controls. Agree the owner-scoped API contract and confirm actions before adding them. There is no runnable agent test yet.

## 8. JWT authentication and security

**Ryan · ryan-jwt fdf7baa**, including earlier JWT work 0b724ee. Account handoff from yxhzg.

| Original | Integrated | Action and reason |
|---|---|---|
| JWT branch K/MainActivity.kt and R/layout/activity_main.xml | K/AccountActivity.kt and R/layout/activity_account.xml | Retained loadProfile, checkAdmin and logout. Moved to Profile so the dashboard can remain the launcher destination after login. |
| K/jwt/ApiService.kt and Models.kt | Same files for profile, admin and logout. Login moved to K/Login and K/model | One login contract and one reusable authorizedCall. Session clearing returns to LoginActivity. |
| K/jwt/TokenStorage.kt, B/Security and B/Services/JwtService.cs | Same paths | Retained Keystore encryption, signature and session validation, role checks, owner claims and revocation. |
| In-memory users in JWT AuthService | B/Services/DemoAccounts.cs | Isolated temporary accounts from real MySQL identities. Startup with a database never substitutes a demo identity. |
| JWT.md and backend/README.md | FRONTEND.md and BACKEND.md | Consolidated run instructions and replaced obsolete statements about empty controllers and absent migrations. |

**Continue here.** Run `python tests/check_jwt.py`. Test owner isolation and revocation in MySQL mode. Confirm the production role policy before assigning elevated roles. All database accounts currently have USER privileges.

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

### Reverse lookup by source branch

| Branch at inspection | Tip | Where the work went |
|---|---|---|
| dv, feature/dashboard | 05268ac | Shared base. See 5, 6 and 9. |
| main | 4ee24ad | Already includes the dashboard merge. Included through the account ancestry. No direct changes to main. |
| owen | ee3052e | Superseded by the account branch below. See 1. |
| Owen_loginAndSignup | 147fef8 | Includes 711016f and ee3052e. Account form, API and migrations in 1 and 9. |
| ryan-jwt | fdf7baa | Login, token and protected account in 1 and 8. |
| fan_retrieve | 23b0b3c | Android history, DTOs and queries distributed across 2–5. |
| jia_update_v2 | 9278545 | Android activity and tests, PUT endpoints and repository in 2–4. |
| jia_update | f3b3f06 | Base only. Use v2. |
| feature/delete_junie | f3b3f06 | No feature-specific delta in the fetched branch. No deletion operation was added. Coordinate with category owners. |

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

### Test evidence

- Restored and built the .NET solution. A fresh local MySQL 8.0.46 test instance ran the account migrations, integration migration and JWT table script. Confirmed auto-increment, created two isolated test accounts and verified independent ownership.
- Checked both sign-in routes, invalid credentials, missing or expired JWTs, USER and ADMIN checks, logout, no-database responses, two sessions and two accounts. GET list/detail checks excluded other owners and deleted records. Each category passed 400, 401, 404 and successful read/update cases.
- Synced Android Studio. Built debug and test APKs, compiled release Kotlin, passed 11 JVM tests and 7 instrumentation tests. Lint finished with 0 errors and 15 warnings covering dependency versions, plural suggestions and numeric formatting.
- After changing the Windows build directory, two consecutive runs of the debug APK, test APK, JVM tests, release Kotlin and lint tasks succeeded. Both APK paths were verified. The device tests below ran before this output-only change.
- In a Pixel 9 emulator, signed in and edited three test entries. Confirmed 7 hours, 42 minutes and 640 kcal in history, on Home and directly in MySQL. Checked filters, Back, session restoration, profile, a 403, logout and a cold restart. Also checked a 360 × 640 dp viewport.
- The local Python environment imported the FastAPI application and exposed no business routes. The pinned Python environment, a physical phone, deployment and actual model calls were not verified.

### Team decisions still open

- [ ] Confirm individual owners for the three categories and verify authorship credits before final submission.
- [ ] Agree how to treat a combined sleep/exercise record when editing the date or deleting one category.
- [ ] Choose a migration plan for existing personal schemas before importing any real data.
- [ ] Decide profile and goal persistence, registration, and account role policy.
- [ ] Agree on chatbot contracts, agent approval flow and the final demo scenarios.
- [ ] Track eight CA capabilities separately from coding ownership. CRUD counts once per operation across all categories.

## Continue safely after dv is published

Run `git status` first. Keep unpublished work on your own branch. Commit selected files there or stash including untracked files if appropriate. Do not use reset or overwrite local work. Fetch, then start a new branch from the published baseline.

```powershell
git fetch origin
git switch -c my-feature-next origin/dv
```

Use a unique name. If you already have unpublished commits, inspect `git log --oneline origin/dv..your-existing-branch` before deciding which to carry over. Cherry-pick only the specific unpublished commits needed on your new branch. If using a stash, inspect it first and apply it on the intended branch. Verify your files and tests before deleting any stash. Ask for review through a pull request into dv. Until the integrated dv is published, origin/dv still points to the earlier dashboard base.
