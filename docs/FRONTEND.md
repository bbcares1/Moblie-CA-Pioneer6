# Android app

Open [frontend/AndroidApp](../frontend/AndroidApp) in Android Studio. We use Kotlin with XML layouts and View Binding.

## Run on an emulator or phone

1. Install Android SDK Platform 37 and Platform-Tools, then sync Gradle. The [app](../frontend/AndroidApp/app/build.gradle.kts) runs on Android 11 (API 30) or later. We use JDK 21 for command-line builds.
2. [Start MySQL and the .NET API](BACKEND.md#local-setup). For chat and goal reviews, also [start FastAPI](BACKEND.md#chat-and-goal-review).
3. Start an emulator or connect a phone by USB. On a phone, enable USB debugging and accept the prompt.
4. In PowerShell, forward port 5288 from the device to the API on your computer.

```powershell
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$adb = "$sdk\platform-tools\adb.exe"
& $adb devices
& $adb reverse tcp:5288 tcp:5288
```

5. Run **app** with the **debug** build variant. Choose **Create an account** or sign in with a test account. To sign out, go to **Profile → Log out** and confirm.

The debug build uses `http://127.0.0.1:5288/`. Run the forwarding command again after reconnecting. If `adb devices` lists more than one device, use `& $adb -s SERIAL reverse tcp:5288 tcp:5288` with the serial of the device you want.

The release build uses the Gradle property `wellnessApiUrl`. It needs a reachable HTTPS URL ending in `/`. The default loopback address is a placeholder.

## Screens

[LoginActivity](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) opens [MainActivity](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/MainActivity.kt) after sign-in. A single [navigation graph](../frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml) connects the main screens and dialogs.

| Screen | Android code |
| --- | --- |
| [Home](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) | [DashboardViewModel](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardViewModel.kt) loads the profile, goals and daily totals. Home and the [daily history screen](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/DayEntriesFragment.kt) share the same entry list and editors. |
| [Records](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordsFragment.kt) | Each tab has its own editor for [sleep](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/SleepEditor.kt), [exercise](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/exercise/ExerciseEditor.kt) or [nutrition](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/meals/MealFormFragment.kt). Tap an entry to edit or delete it. |
| [AI](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/chat/ChatFragment.kt) | [ChatViewModel](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/chat/ChatViewModel.kt) keeps the conversation and draft when the screen rotates or the user changes tabs. The [goal review](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/agent/AgentFragment.kt) has separate views for a new review and saved recommendations. |
| [Profile](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/ProfileFragment.kt) | The [profile editor](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) waits for the saved values before it accepts input. Rotating the phone keeps the draft. Changing a goal also changes the target on Home. |

## Saving an exercise entry

When you save a walk in **Records → Exercise**, the [exercise API](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/ExerciseApiService.kt) sends the date, activity and minutes to the server. After the server checks the daily limit and saves the walk, Records reloads the list. Home fetches the new total when you return.

We ran into a problem when rotating the phone during a save. The form reopened while the first request was still running. The sleep and exercise editors now keep that request in a [ViewModel](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordSaveViewModel.kt). The Save button stays disabled until the request finishes.

[RetrofitClient](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/RetrofitClient.kt) supplies the API address. [TokenStorage](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/TokenStorage.kt) keeps the encrypted session token in private preferences using an Android Keystore key. [authorizedCall](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/ApiService.kt) attaches it to protected requests. A 401 clears the matching session. A 403 leaves the user signed in.

## Tests

Run these commands in `frontend/AndroidApp`. The [unit tests](../frontend/AndroidApp/app/src/test/java/com/example/androidapp) run without a device.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The [dashboard tests](../frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp/DashboardTest.kt) edit the profile. First sign in to Wello with a test account on the device. Keep it connected and run these commands in the PowerShell window where you set `$adb`.

```powershell
.\gradlew.bat :app:assembleDebugAndroidTest
$out = (.\gradlew.bat -q :app:properties --property buildDir | Select-String '^buildDir: ').Line -replace '^buildDir: ', ''
& $adb install -r "$out/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
& $adb shell am instrument -w com.example.androidapp.test/androidx.test.runner.AndroidJUnitRunner
```

[Project overview](../README.md) · [Backend and database](BACKEND.md)
