# CA requirements

We implemented the six required features and both optional ones, JWT authentication and an AI agent. Login and logout count together. Each of the four record operations counts once across sleep, exercise and nutrition.

## Features

| Feature | In the app | Implementation |
| --- | --- | --- |
| Login and logout | Sign in with an account number and password. Log out from **Profile**. | [LoginController](../backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) checks the credentials and revokes the session on logout. Android clears the back stack. |
| Create | Tap **Add** on Home to log one or more values for today. | [LogRecordService](../backend/AndroidBackend/AndroidBackend/Services/LogRecordService.cs) saves the entries together and skips blank fields. |
| Retrieve | Tap a total on Home to open that category's history. | [RecordsFragment](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordsFragment.kt) shows individual entries. [DailySummaryService](../backend/AndroidBackend/AndroidBackend/Services/DailySummaryService.cs) adds up the same records for Home. |
| Update | Open an entry in **Records**, change the value and save. | The [sleep](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/SleepEditor.kt), [exercise](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/exercise/ExerciseEditor.kt) and [meal](../frontend/AndroidApp/app/src/main/java/com/example/androidapp/meals/MealFormFragment.kt) editors send the change using the entry ID. |
| Delete | Open a record and confirm the deletion. | The [record APIs](BACKEND.md#routes) check who owns the entry. It then disappears from the list and the total for that day. |
| Chatbot | In **AI**, ask “How active was I today?” | [PromptService](../backend/AndroidBackend/AndroidBackend/Services/PromptService.cs) adds goals and seven days of summaries to the [wellness prompt](../backend/AndroidBackend/AndroidBackend/Prompts/WellnessChat.txt). The chatbot can answer follow-up questions. |
| JWT authentication | Open **Profile → Account and session** to check the session and its expiry time. | [JWT validation](../backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs) checks the token and session. The API uses the user ID from the token to look up records. |
| Agentic AI | Tap **Review goals with AI** on Home. | The model chooses which tools to call. [AgentService](../backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) runs them for the signed-in user. |

## Goal review

In the [README example](../README.md#try-a-goal-review), the chatbot answers a question about today’s 24-minute walk. The agent checks several days of records before suggesting a change to the user’s routine.

The [agent](../backend/AIService/routers/agent_router.py) reads the targets with `get_goals`. It can call `get_sleep_records` and `get_exercise_records` for the last three or seven days. For each goal, we only average the days with entries. The API requires at least three logged days and an average below the target before it accepts a suggestion.

When the model calls `save_recommendation`, the app asks the user to decide. **Save recommendation** stores the suggestion in MySQL. **Dismiss** discards it. The [API](../backend/AndroidBackend/AndroidBackend/Controllers/AgentController.cs) accepts the decision once, from the same session.

## Team responsibilities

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
