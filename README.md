# Wello

Wello is an Android app by Pioneer6 for the Mobile Application Development CA.

You can log sleep, exercise and meals, then tap any total on Home to see the entries behind it. The chatbot answers questions about the past week. A goal review compares your sleep and exercise with the targets you set in Profile.

![The Android dashboard calls ASP.NET Core. The API stores records in MySQL and calls FastAPI for chat and goal reviews. FastAPI connects to OpenRouter.](docs/images/architecture.png)

## Run locally

1. [Set up MySQL and start the .NET API](docs/BACKEND.md#local-setup). If you have an older database, [check the migration](docs/BACKEND.md#prepare-mysql) before upgrading.
2. For chat and goal reviews, [start FastAPI](docs/BACKEND.md#chat-and-goal-review) in a second terminal. The service tries a free OpenRouter model first. The backup model can use paid credit.
3. Open [frontend/AndroidApp](frontend/AndroidApp) in Android Studio. [Forward port 5288](docs/FRONTEND.md#run-on-an-emulator-or-phone), run the app and create an account.

## Try a goal review

For the [exercise example](docs/DESIGN.md), start with a new account.

1. Open **Profile → Edit goals**. Fill in your name, height and weight. Set sleep to 7.5 hours and exercise to 55 minutes. Tap **Save profile**.
2. Tap **Add** on Home. Enter 7.5 hours of sleep and 24 minutes of exercise, then tap **Save record**.
3. In **AI**, tap **How active was I today?** The reply should match the 24 minutes on Home.
4. In **Records**, add 7.5 hours of sleep and 36 minutes of exercise for each of the previous two days. Use the date field in each form.
5. On Home, tap **Review goals with AI**. The three days average 32 minutes of exercise, 23 minutes short of the daily goal. If you save a suggestion, you’ll find it under the bookmark in **AI**.

## Documentation

- [CA requirements and team responsibilities](docs/REQUIREMENTS.md)
- [Wello design and screenshots](docs/DESIGN.md)
- [Android screens, navigation and device tests](docs/FRONTEND.md)
- [Backend, database, API routes and tests](docs/BACKEND.md)
