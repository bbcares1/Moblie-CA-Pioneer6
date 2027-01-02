# Wello design

[Daily Balance in Figma](https://www.figma.com/design/tI7NMl7kYgxW6o1A8IBogG/?node-id=2-17) · [App icon and wordmark](https://www.figma.com/design/tI7NMl7kYgxW6o1A8IBogG/?node-id=41-8105)

In our first version, height, weight and BMI took up the top of Home. We moved them to Profile to make room for today’s entries. You can now check a total and correct an entry on the same screen.

<p>
  <img src="images/home.png" width="24%" alt="Today’s goals and entries">
  <img src="images/records.png" width="24%" alt="Exercise records by date">
  <img src="images/chat.png" width="24%" alt="Wello chat and goal review">
  <img src="images/profile.png" width="24%" alt="Profile and daily goals">
</p>

We took these screenshots on an Android 17 emulator with a test account.

## Home and Records

In the example above, the 24 minutes on Home come from one walk. Tap **Exercise** to see that walk alongside the previous days’ entries. If you take a second walk today, the total changes and both walks stay in the list.

The marks beside each goal fill up as you log more. Once you reach the goal, the bar stays full and the number keeps increasing. A dash means nothing has been logged yet.

Tap a day at the top of Home to see that day’s entries across all three categories. Use the calendar for an earlier week.

## Two ways to log a meal

If you only have the calorie count, tap **Add** on Home and leave sleep and exercise blank. For a photo, food name or an earlier date, use **Records → Nutrition → Add meal**. You can also tap a meal you’ve already logged to add a photo later.

## Chat and goal review

After the first question, the chat header shrinks to leave more room for replies. You can switch to Records to check a number and return to the same conversation.

The goal review shows how many days went into each average. If you logged exercise on three days last week, Wello averages those three days and skips the other four. Tap the bookmark to see your saved suggestions.

## Icon and colours

The [W in Wello](../frontend/AndroidApp/app/src/main/res/drawable/ic_wello.xml) doubles as a person with raised arms. We use lime (`#C0F96A`) for page headers and the selected tab, near-black (`#151819`) for text and main buttons, and pale green (`#EBFDD0`) for totals and suggestions.

We keep the [colours](../frontend/AndroidApp/app/src/main/res/values/colors.xml) and [styles](../frontend/AndroidApp/app/src/main/res/values/styles.xml) in Android resources. For example, Home uses the same [row layout](../frontend/AndroidApp/app/src/main/res/layout/row_record.xml) as Records.
