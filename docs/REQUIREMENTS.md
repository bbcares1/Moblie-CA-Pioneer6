# CA requirements

The eight features below follow the table on page 3 of the Mobile Application Development CA brief. Login and logout count as one feature. Each record operation counts once across sleep, exercise and nutrition.

## Features

| Requirement | Where to try it | How it works |
| --- | --- | --- |
| Login and logout | Sign in, then open **Information** to log out. | [LoginController](../backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) checks the credentials through the authentication service. Signing out revokes the session and clears the Android task. |
| Create | On **Home**, tap **Log record**. Enter sleep, exercise or calories in any combination. | [LogRecordService](../backend/AndroidBackend/AndroidBackend/Services/LogRecordService.cs) saves the filled fields together. **Records** also lets you add an entry for a specific date. |
| Retrieve | Tap a Home card to open that category's history. | [RecordsFragment](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordsFragment.kt) shows individual entries. [DailySummaryService](../backend/AndroidBackend/AndroidBackend/Services/DailySummaryService.cs) adds up the same records for Home. |
| Update | Open an entry in **Records**, change the value and save. | The [sleep](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/SleepEditor.kt), [exercise](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/exercise/ExerciseEditor.kt) and [meal](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/meals/MealFormFragment.kt) editors send the change using the entry ID. |
| Delete | Remove an entry in **Records**, then check the list and today's total. | The [record APIs](BACKEND.md#routes) check ownership. Deleted entries no longer count towards the daily totals. |
| Chatbot | In **AI**, ask “How active was I today?” | [PromptService](../backend/AndroidBackend/AndroidBackend/Services/PromptService.cs) adds goals and seven days of summaries to the [wellness prompt](../backend/AndroidBackend/AndroidBackend/Prompts/WellnessChat.txt). The chatbot can answer follow-up questions. |
| JWT authentication | Sign out and sign in with a different account. | [JWT validation](../backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs) checks the token and active session. The API uses the signed-in identity to look up records. |
| Agentic AI | Tap **Analyse my wellness**, then save or dismiss a suggestion. | [AgentService](../backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) runs the tools selected by the model. Only a suggestion the user accepts is saved in MySQL. |

The first six features are mandatory. We chose both extensions in the appendix. The dashboard and profile support these features. For example, changing the exercise goal updates the target on Home and the next AI review.

## Goal review

A user who logs 5, 6 and 5.5 hours of sleep against an 8-hour goal averages 5.5 hours. The chatbot can explain that result. The agent can also offer a change to the user's bedtime routine and ask whether to save it.

The [agent](../backend/AIService/routers/agent_router.py) can call `get_goals`, `get_sleep_records` and `get_exercise_records`. It can look at three or seven days. A missing day is excluded from the average. A suggestion needs at least three logged days and an average below the target.

A `save_recommendation` tool call prepares a suggestion for review. The [decision endpoint](../backend/AndroidBackend/AndroidBackend/Controllers/AgentController.cs) accepts one decision from the same session. **Save recommendation** adds it to the user's saved list. **Dismiss** leaves the database unchanged. If both goals are met, the review can finish without suggesting anything.

## Team responsibilities

We divided the work by feature. We agreed on the shared screens and API contracts, then tested the complete flows together.

| Team member | Main area |
| --- | --- |
| Owen | Registration, login and logout |
| Ryan | JWT authentication and session handling |
| Jialu | Sleep records |
| Hongfan | Exercise records |
| Junie | Nutrition records and the Records screen |
| Michael | User profile and daily goals |
| Martin | Dashboard and chatbot |
| Imran | Agentic AI, integration and automated tests |

[Android app](FRONTEND.md) · [Backend and database](BACKEND.md) · [Project overview](../README.md)
