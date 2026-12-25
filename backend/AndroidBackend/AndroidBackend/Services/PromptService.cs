using System.Text.Json;
using AndroidBackend.DTOs;
using static System.FormattableString;

namespace AndroidBackend.Services;

public sealed record ChatDay(DateOnly Date, double? SleepHours, int? ExerciseMinutes, int? Calories);

public sealed class PromptService
{
    private static readonly string Instructions = File.ReadAllText(
        Path.Combine(AppContext.BaseDirectory, "Prompts", "WellnessChat.txt"));

    public string Build(DateOnly today, ChatDay[]? week, ChatGoals goals)
    {
        var days = week ?? [];
        var logs = days.Where(d => d.SleepHours != null || d.ExerciseMinutes != null || d.Calories != null);
        return string.Join("\n",
            Instructions,
            Invariant($"Today: {today:yyyy-MM-dd}. Last 7 days: {today.AddDays(-6):yyyy-MM-dd} through {today:yyyy-MM-dd} inclusive."),
            week == null ? "Saved records unavailable. Only app goals are available." : "Saved records:",
            Summary("Sleep", "hours", days.Select(d => d.SleepHours), goals.SleepHours),
            Summary("Exercise", "minutes", days.Select(d => (double?)d.ExerciseMinutes), goals.ExerciseMinutes),
            Summary("Nutrition", "kcal", days.Select(d => (double?)d.Calories), goals.Calories),
            "Daily logs: " + JsonSerializer.Serialize(logs, JsonSerializerOptions.Web));
    }

    // Keep each goal comparison next to its measurement so the model need not calculate differences.
    private static string Summary(string metric, string unit, IEnumerable<double?> values, double goal)
    {
        var all = values.ToArray();
        var logged = all.OfType<double>().ToArray();
        var target = Invariant($"{metric}: daily goal {goal} {unit}.");
        if (logged.Length == 0) return target + " No saved data for this metric.";

        string Compare(double value)
        {
            var delta = Math.Round(value - goal, 2);
            var difference = delta == 0 ? "met goal" :
                Invariant($"{Math.Abs(delta)} {unit} {(delta > 0 ? "above" : "below")} goal");
            return Invariant($"{value} {unit} ({difference})");
        }

        var today = all.Last() is double amount ? Compare(amount) : "not recorded";
        var average = Compare(Math.Round(logged.Average(), 2));
        return Invariant($"{target} Today: {today}. Last 7 days: {logged.Length} days logged, average {average}, total {logged.Sum():0.##} {unit}, {logged.Count(x => x >= goal)} days at or above goal.");
    }
}
