# Wello

[Daily Balance in Figma](https://www.figma.com/design/tI7NMl7kYgxW6o1A8IBogG/?node-id=2-17) · [App icon and wordmark](https://www.figma.com/design/tI7NMl7kYgxW6o1A8IBogG/?node-id=41-8105)

We started with the question people are likely to ask when they open Wello. How much sleep, exercise and food have I logged today? Home puts those three totals next to the user's goals. Each total opens its history. The entries underneath can be edited directly.

<p>
  <img src="images/home.png" width="24%" alt="Today’s goals and entries">
  <img src="images/records.png" width="24%" alt="Exercise records by date">
  <img src="images/chat.png" width="24%" alt="Wello chat and goal review">
  <img src="images/profile.png" width="24%" alt="Profile and daily goals">
</p>

These screens are from the Android 17 emulator using a test account.

## Reading the numbers

The exercise row above shows a 24-minute walk against a 55-minute goal. The dark marks show how much of the goal is complete. The number stays visible even when the user goes over the goal. A dash means there is no entry for that day.

The week starts on Monday. Tap an earlier date for a list of that day's entries. The calendar reaches further back. In Records, entries are grouped by date so that two walks on the same day can be edited separately.

## Adding and editing

**Add** opens a short form over Home. A user can log several values at once and leave the others blank. For a specific date, activity, note or meal photo, use the editor in Records. The editors keep the field labels visible while typing. Deletion requires a separate confirmation.

## Chat and goal review

A question such as “How active was I today?” uses the same totals as Home. After the first question, a shorter header leaves more room for replies. Switching tabs keeps the conversation in the current session.

**Review goals with AI** shows the averages and how many days were logged. The user can save a suggestion or dismiss it. The bookmark opens the saved list.

## Shared elements

The W in the [app icon](../frontend/AndroidApp/app/src/main/res/drawable/ic_wello.xml) forms a person with raised arms. We use lime (`#C0F96A`) for the main header and selected navigation item, ink (`#151819`) for text and primary actions, and a lighter green (`#EBFDD0`) for summaries and suggestions.

The [colours](../frontend/AndroidApp/app/src/main/res/values/colors.xml), [text and button styles](../frontend/AndroidApp/app/src/main/res/values/styles.xml) and [XML layouts](../frontend/AndroidApp/app/src/main/res/layout) are shared across screens. The [Android guide](FRONTEND.md) explains how the fragments and API calls fit together.
