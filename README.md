# Wello

Wello is an Android app by Pioneer6 for the SA4108 Mobile Application Development CA.

Track sleep, exercise and meals in one place. Tap a day to see what you logged, or a total to open the history for that category. Wello can answer questions about the past week and suggest a change to your routine.

![The Android dashboard calls ASP.NET Core. The API stores records in MySQL and calls FastAPI for chat and goal reviews. FastAPI connects to OpenRouter.](docs/images/architecture.png)

## Run locally

1. **Database and API.** Follow the [MySQL and .NET 10 setup](docs/BACKEND.md#local-setup) in the first terminal. Use a fresh database for testing. If you have an older database, [check the Records migration](docs/BACKEND.md#prepare-mysql) before upgrading.
2. **AI service.** In a second terminal, [start FastAPI](docs/BACKEND.md#chat-and-goal-review) with your OpenRouter key. Both AI features try the free model first. The paid fallback can use account credit. The rest of the app works without this service.
3. **Android.** Open [frontend/AndroidApp](frontend/AndroidApp) in Android Studio. [Forward port 5288](docs/FRONTEND.md#run-on-an-emulator-or-phone), run the debug app and create an account.

## Try it

In **Profile → Edit goals**, set a daily exercise goal of 55 minutes. On a day with no exercise entries, tap **Add** on Home and record 24 minutes. The exercise row now shows 24 minutes against the 55-minute goal. Ask **AI → How active was I today?** and compare the answer with Home.

Add sleep and exercise entries on two more dates in **Records**. Tap **Review goals with AI**. If the review suggests a habit, choose **Save recommendation** and open the bookmark in **AI** to find it again.

## Project guide

- [CA requirements and team responsibilities](docs/REQUIREMENTS.md)
- [Wello design and screenshots](docs/DESIGN.md)
- [Android screens, navigation and device tests](docs/FRONTEND.md)
- [Backend, database, API routes and tests](docs/BACKEND.md)
