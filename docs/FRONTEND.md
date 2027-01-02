# Android app

Open [frontend/AndroidApp](../frontend/AndroidApp) in Android Studio. This folder contains the Gradle project and the `app` module. The screens use Kotlin, XML layouts and View Binding.

## Run on an emulator or phone

1. Install Android SDK Platform 37 and Platform-Tools. Let Android Studio sync Gradle. The [build](../frontend/AndroidApp/app/build.gradle.kts) supports Android 11 (API 30) and later. We use JDK 21 for the command-line build.
2. [Start MySQL and the API](BACKEND.md#local-setup). Start [FastAPI](BACKEND.md#chat-and-goal-review) as well for the AI tab.
3. Start an emulator or connect a phone with USB debugging enabled. Accept the debugging prompt on the phone.
4. Forward the API port. In PowerShell on Windows, run the following with a single device connected.

```powershell
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$adb = "$sdk\platform-tools\adb.exe"
& $adb devices
& $adb reverse tcp:5288 tcp:5288
```

5. Run **app** with the **debug** build variant. Choose **Create an account** or sign in with a test account. To sign out, go to **Profile → Log out** and confirm.

The debug build calls `http://127.0.0.1:5288/` on the device. ADB forwards that port to the computer running .NET. Repeat the forwarding step after reconnecting. With several devices, use `& $adb -s SERIAL reverse tcp:5288 tcp:5288` with the serial shown by `adb devices`.

The release build uses the Gradle property `wellnessApiUrl`. It needs a reachable HTTPS URL ending in `/`. The default loopback address is a placeholder.

## Screens

[LoginActivity](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) opens [MainActivity](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/MainActivity.kt) after sign-in. A single [navigation graph](../frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml) connects the main screens and dialogs.

| Screen | What happens |
| --- | --- |
| [Home](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) | Today's totals appear beside the user's goals. Tap a total to open that category in Records. **Add** saves today's values in one request. The week strip and calendar open the [entries for a past date](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/DayEntriesFragment.kt). |
| [Records](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordsFragment.kt) | Each tab has its own editor for [sleep](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/SleepEditor.kt), [exercise](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/exercise/ExerciseEditor.kt) or [nutrition](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/meals/MealFormFragment.kt). Tap an entry to edit or delete it. |
| [AI](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/chat/ChatFragment.kt) | [ChatViewModel](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/chat/ChatViewModel.kt) keeps the conversation and draft when the screen rotates or the user changes tabs. The [goal review](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/agent/AgentFragment.kt) has separate views for a new review and saved recommendations. |
| [Profile](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/ProfileFragment.kt) | The [profile editor](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) waits for the saved values before it accepts input. Rotating the phone keeps the draft. Changing a goal also changes the target on Home. |

See [Wello's design](DESIGN.md) for the screen layouts and shared controls.

## From a screen to MySQL

For example, saving a walk in **Records → Exercise** sends the date, activity and minutes through the [exercise API](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/ExerciseApiService.kt). The server checks the daily total and saves the entry. Records refreshes the list. Returning to Home loads the updated total from the dashboard API. Sleep and exercise each keep pending saves in a [ViewModel](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordSaveViewModel.kt) so rotating the screen doesn't start a second request.

[RetrofitClient](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/RetrofitClient.kt) supplies the API address. [TokenStorage](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/TokenStorage.kt) keeps the encrypted session token in private preferences using an Android Keystore key. [authorizedCall](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/ApiService.kt) attaches it to protected requests. A 401 clears the matching session. A 403 leaves the user signed in.

## Tests

Run these commands in `frontend/AndroidApp`. The [unit tests](../frontend/AndroidApp/app/src/test/java/com/example/androidapp) run without a device.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

For the [dashboard tests](../frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp/DashboardTest.kt), sign in first using a disposable MySQL account. The tests edit the profile. With the device still connected, use the same PowerShell session as above.

```powershell
.\gradlew.bat :app:assembleDebugAndroidTest
$out = (.\gradlew.bat -q :app:properties --property buildDir | Select-String '^buildDir: ').Line -replace '^buildDir: ', ''
& $adb install -r "$out/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
& $adb shell am instrument -w com.example.androidapp.test/androidx.test.runner.AndroidJUnitRunner
```

[Project overview](../README.md) · [Backend and database](BACKEND.md)
