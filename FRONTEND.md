# Android development guide

**Pioneer6 · dv** &nbsp; / &nbsp; [Start here](README.md) · [Backend contracts](BACKEND.md) · [Source](frontend/AndroidApp/app/src/main)

The first screen asks for an account number. After sign-in, Home shows today's saved totals from the API. Tap a card to see that category's history. **Preview daily totals** only changes the local view. To persist a correction, tap an existing history entry and choose **Save changes**.

## Run the app

1. Install Android Studio with the Android 37.0 SDK platform, platform-tools and a full JDK. The tested setup uses Studio's bundled JBR 25, AGP 9.5.3 and the repository Gradle wrapper. Use an emulator or a phone on Android 11 or later (minimum API 30). For USB, enable USB debugging and authorise the PC on the phone.
2. Open [frontend/AndroidApp](frontend/AndroidApp) as the Android Studio project and sync Gradle. Select **app** and **debug**. Do not open the outer frontend directory as a Gradle project.
3. [Start the API](BACKEND.md#start-the-api) from the repository root. In VS Code, **Terminal → Run Task → Run Android backend** starts the .NET Android profile. If using a connection string set in PowerShell, start the API from that same shell. Keep it running.
4. With one device connected, choose **Terminal → Run Task → Connect Android device** in VS Code. On Windows this task uses the default SDK. Alternatively, use the following in a second PowerShell terminal. Adjust `$sdk` for a custom install. With multiple devices, insert `-s SERIAL` before `reverse` for the chosen device.

```powershell
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$adb = "$sdk\platform-tools\adb.exe"
& $adb devices
& $adb reverse tcp:5288 tcp:5288
& $adb reverse --list
```

5. Run **app** in Android Studio. With no database, use the temporary student1, student2 or admin credentials printed at startup. With MySQL, use a database test account. Repeat port forwarding after reconnecting. For a phone, keep the USB connection active.
6. To sign out, open **Profile → Account and sign out → Log out**. Android clears the task. Back should not reveal the account.

The debug API URL is `http://127.0.0.1:5288/` through ADB reverse. The release variant reads the Gradle property `wellnessApiUrl` and requires an accessible HTTPS server with a trailing slash. Its loopback default is a placeholder. Keep local SDK paths and credentials out of Git.

**Troubleshooting** If Gradle mentions `jlink.exe`, select a full JDK under Gradle settings and set `JAVA_HOME` for command-line builds. A VS Code extension's embedded runtime may lack JDK tools. A 503 on history in the no-database demo is expected.

**Build output** On Windows, Gradle writes generated files for OneDrive checkouts to `%LOCALAPPDATA%\Pioneer6\<checkout-id>\app`. This avoids file locks and unreadable synced placeholders. Other checkouts use `app/build`. After pulling the change, sync Gradle in Android Studio. The commands under [Verify a change](#verify-a-change) locate the current APKs.

## Chatbot

[Start the local model and FastAPI](BACKEND.md#run-the-local-chatbot) and sign in. The fifth tab opens [ChatFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/chat/ChatFragment.kt). Tap a suggested question or type and send one. The activity-scoped ViewModel retains the transcript and draft when rotating or switching tabs. Closing the task, logout or process death clears them. Only completed turns enter the next request. Retry uses the current goals and re-queries the saved records. Previews never enter the request.

## Navigation and screen ownership

```mermaid
flowchart TD
    L[LoginActivity] -->|New or restored session| M[MainActivity]
    M --> H[DashboardFragment]
    H -->|Sleep or exercise card| R[RecordsFragment]
    H -->|Nutrition card| N[MealsFragment]
    M -->|Records tab| R
    M -->|Meals tab| N
    M -->|Chatbot tab| C[ChatFragment]
    R -->|Select record| U[UpdateActivity]
    N -->|Select meal| U
    U -->|RESULT_OK| S[Reload originating list]
    H -->|Preview daily totals| T[LogRecordFragment]
    M -->|Profile tab| P[ProfileFragment]
    H -->|Profile card| P
    P --> A[AccountActivity]
    A -->|Log out| L
```

[MainActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/MainActivity.kt) hosts a single NavHostFragment. The [graph](frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml) uses Home and Chatbot fragments plus dialog destinations. Sheets close on Back. The history preview action pops to Home before opening the local editor. The dashboard uses a graph-scoped ViewModel and view-scoped observations. Release view references in `onDestroyView` if keeping a callback, as HistorySheet does for reload.

| Location under app/src/main | Purpose |
|---|---|
| `java/com/example/androidapp` | LoginActivity, MainActivity, AccountActivity and UpdateActivity |
| `Login/` and `model/` under that package | Existing account repository, login interface and request/response data classes. Preserve the existing uppercase Login folder on case-sensitive systems. |
| `api/`, `repository/`, `jwt/` | One Retrofit client, feature interfaces, repositories, bearer and session handling |
| `dashboard/DashboardFragment.kt` | Verifies the account, reads current totals and routes taps |
| `dashboard/DashboardCards.kt` and `DashboardData.kt` | Render metrics, goals and local profile. An em dash means a value is unavailable. |
| `dashboard/DashboardSheetFragments.kt` | Records, meals, profile and preview. Receives a successful edit result. |
| `dashboard/DashboardSheets.kt` | Groups history by day, inflates rows and validates local inputs |
| `res/layout`, `res/menu`, `res/navigation` | Screen XML, tabs and destinations |
| `res/values`, `res/values-w360dp-h790dp` | Shared colour, text, style and size resources, including larger-screen overrides |

## Shared design

```text
┌─────────────────────────────────┐
│ Avatar    Greeting         Edit │
│ Height       Weight        BMI  │
├─────────────────────────────────┤
│ Today                   Refresh │
│ Sleep      amount · goal   ring │
│ Exercise   amount · goal   ring │
│ Nutrition  amount · goal   ring │
│       Preview daily totals      │
├─────────────────────────────────┤
│ Home    Records  Meals  Profile │
└─────────────────────────────────┘
```

| Resource in [colors.xml](frontend/AndroidApp/app/src/main/res/values/colors.xml) | Hex | Use |
|---|---|---|
| primary / dark_blue / secondary_blue | #1565C0 / #0D47A1 / #1976D2 | Actions and profile gradient |
| selected_tab / page / surface | #E3F2FD / #F5F9FF / #FFFFFF | Selected navigation, screen and card |
| ink / secondary_text / outline | #172B4D / #52657A / #D7E3F4 | Titles, supporting text and dividers |
| sleep / exercise / nutrition | #4959B3 / #087365 / #AC580E | Category icons and progress rings |
| success / error | #2E7D32 / #C62828 | Feedback with explanatory text |

- Use the sans-serif theme. Titles are 24–28sp, metric values 26–30sp, action labels 16sp, secondary text 13–15sp. Use sp for text and dp for layout.
- Reuse `page_margin` at 12/18dp, `gap` at 8/14dp and `button_height` at 48/56dp. Metric cards use 22dp corners, primary actions use 17dp. Use a scrollable form and leave system bar and keyboard insets clear.
- Use `SheetTitle` for headers, `SheetSubtitle` for instructions and `InputLayout` for labelled fields. Keep each label visible, including when the field is filled. Use the existing platform date picker. Send dates as `yyyy-MM-dd`, with durations in hours or minutes and energy in kcal.
- During a request, prevent repeat submissions. Display errors near the affected controls and restore the controls in every exit path. Keep empty history, unavailable storage and authentication failure distinct. Where confirmation is needed, name the consequence and provide Cancel. Offline logout already follows this pattern.
- Use `strings.xml` for shared content, `auth_strings.xml` for account text and `record_strings.xml` for edits and filters. Avoid matching a row by its translated label.

### Reusable XML

These snippets belong inside a parent with the Android XML namespace. Use the shared styles in [styles.xml](frontend/AndroidApp/app/src/main/res/values/styles.xml).

```xml
<TextView style="@style/SheetTitle" android:text="@string/sleep" />

<com.google.android.material.textfield.TextInputLayout
    style="@style/InputLayout" android:hint="@string/sleep_hours">
    <com.google.android.material.textfield.TextInputEditText
        android:id="@+id/sleepHours"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:inputType="numberDecimal" />
</com.google.android.material.textfield.TextInputLayout>

<com.google.android.material.button.MaterialButton
    android:id="@+id/save"
    style="@style/ActionButton"
    android:text="@string/record_save" />
```

For a dashboard card, reuse `<include android:id="@+id/sleepCard" layout="@layout/card_metric" />`. For a history row, use `RowHistoryBinding.inflate(LayoutInflater.from(context), rows, true)` and capture the actual record in the click listener. Keep the original record ID when launching the editor.

## Connect a screen

1. Check the [API contract](BACKEND.md#api-reference). Add a data class under `model` matching JSON and a suspend function on the relevant feature interface. Use the existing Retrofit instance.
2. Pass `TokenStorage(requireContext())` into the repository. The shared `authorizedCall` reads the encrypted token and supplies one Bearer header. On 401 it clears the matching session. A 403 retains the account.
3. Inflate XML using View Binding. A fragment with a layout constructor can bind the supplied view locally in `onViewCreated`. Use `viewLifecycleOwner.lifecycleScope` for network calls. Handle expired sessions, HTTP errors and connectivity separately.
4. Add the destination to the graph, link the existing card or tab and check Back, rotation and sign-out. Keep app-internal activities unexported.
5. Add repository contract tests and exercise the real route using an isolated database.

```kotlin
// Inside DashboardFragment.onViewCreated
val binding = FragmentDashboardBinding.bind(view)
binding.sleepCard.root.setOnClickListener {
    val args = Bundle().apply { putString("category", "sleep") }
    findNavController().navigate(R.id.records, args)
}
```

```kotlin
// WellnessApiService
@GET("api/records/sleep")
suspend fun getSleepRecords(
    @Header("Authorization") authorization: String
): Response<List<WellnessRecord>>

// Inside a suspend repository method
val response = authorizedCall(storage, apiService::getSleepRecords)
    ?: throw SessionExpiredException()
if (!response.isSuccessful) throw HttpException(response)
return response.body() ?: throw IOException("Missing record list")
```

The login repository uses `POST api/account/login`. `TokenStorage` stores ciphertext and an IV in private preferences, with the key in Android Keystore. Do not pass passwords or tokens through Intent extras or log them. Only send editable fields, record type and row ID to the update screen.

## Verify a change

Run these commands from `frontend/AndroidApp` on Windows. Use the device terminal from [Run the app](#run-the-app) so that `$adb` is set.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin :app:lintDebug
.\gradlew.bat :app:assembleDebugAndroidTest
$out = (.\gradlew.bat -q :app:properties --property buildDir | Select-String '^buildDir: ').Line -replace '^buildDir: ', ''
& $adb install -r "$out/outputs/apk/debug/app-debug.apk"
```

Open the installed app, sign in to the local test API, then use the same terminal to install the test APK **without clearing app data**. The dashboard tests require a signed-in session. Select your serial when several devices are connected.

```powershell
& $adb install -r "$out/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
& $adb shell am instrument -w com.example.androidapp.test/androidx.test.runner.AndroidJUnitRunner
```

Check small screens, keyboard, failed login, app restart, date/search filters, each edit, profile changes, Back and logout. Repeat the edit after refreshing to verify persistence. Preview values should never create history rows.

## Course references and remaining work

- Android/02 View Binding p. 9 and Fragments p. 38 cover inflation and view lifetime. Compare [FirstFragment in the December 4 walkthrough](https://github.com/darryl1975/AndroidWalkthrough20261204) with the view-local binding used here.
- Android/04 Activity and Intent plus `Android/Solutions/ExplicitIntent.zip` demonstrate extras and activity results. Compare [PhotoAdapter in the December 10 walkthrough](https://github.com/darryl1975/AndroidWalkthrough20261210) with the existing history row binding.
- The [December 14 Android walkthrough](https://github.com/darryl1975/AndroidWalkthrough20261214) uses RetrofitClient and UserApiService. [SA63 PracticeDemo](https://github.com/darryl1975/SA63_PracticeDemo) shows repository separation. Android/02 Data Storage and Android/04 Threads relate to private preferences and background I/O.

Remaining work includes signup, durable profile and goals, creating/deleting records and agent interfaces. The app currently loads all three histories for today's summary. Consider a shared summary endpoint when the team decides how to handle longer histories.
