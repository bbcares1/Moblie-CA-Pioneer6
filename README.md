# Wellness

Wellness is an Android app by Pioneer6 for the SA4108 Mobile Application Development CA.

Log sleep, exercise and meals on **Home**. Tap a total to see the entries behind it. In **AI**, ask about your recent records or review your goals and decide whether to save a recommendation.

![The Android dashboard calls ASP.NET Core. The API stores records in MySQL and calls FastAPI for chat and goal reviews. FastAPI connects to OpenRouter.](docs/images/architecture.png)

## Run locally

1. **Database and API.** Follow the [MySQL and .NET 10 setup](docs/BACKEND.md#local-setup) in the first terminal. Use a fresh database for testing. If you have an older database, [check the Records migration](docs/BACKEND.md#prepare-mysql) before upgrading.
2. **AI service.** In a second terminal, [start FastAPI](docs/BACKEND.md#chat-and-goal-review) with your OpenRouter key. Both AI features try the free model first. The paid fallback can use account credit. The rest of the app works without this service.
3. **Android.** Open [frontend/AndroidApp](frontend/AndroidApp) in Android Studio. [Forward port 5288](docs/FRONTEND.md#run-on-an-emulator-or-phone), run the debug app and create an account.

## Try it

To try the example in the diagram, set your exercise goal to 50 minutes in **Information**. If you have no exercise recorded today, use **Log record** to add 55 minutes. Tap **AI → How active was I today?** and compare the reply with Home.

For a goal review, add sleep and exercise entries on three different dates in **Records**. Tap **Analyse my wellness**. If the review suggests a habit, choose **Save recommendation** and reopen it under **View saved recommendations**.

## Project guide

- [CA requirements and team responsibilities](docs/REQUIREMENTS.md)
- [Android screens, navigation and device tests](docs/FRONTEND.md)
- [Backend, database, API routes and tests](docs/BACKEND.md)
