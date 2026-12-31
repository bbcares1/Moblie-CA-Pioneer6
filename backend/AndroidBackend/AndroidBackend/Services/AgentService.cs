using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.Extensions.Caching.Memory;

namespace AndroidBackend.Services;

// Author: Imran. This service is scoped to one authenticated request.
public sealed class AgentService(DailySummaryService summaries, IHttpClientFactory clients, IMemoryCache cache)
{
    public async Task<ReviewResult> ReviewAsync(int userId, string session, ReviewRequest goals, CancellationToken ct)
    {
        using var ai = clients.CreateClient("FastAPI");
        if (ai.BaseAddress?.IsLoopback != true)
            throw new HttpRequestException("Agent service must run locally.");

        var today = DateOnly.FromDateTime(DateTime.UtcNow.AddMinutes(goals.OffsetMinutes));
        var turns = new List<List<Observation>>();
        var checks = new List<string>();
        GoalCheck? sleep = null, exercise = null;
        bool readGoals = false;
        using var timeout = CancellationTokenSource.CreateLinkedTokenSource(ct);
        timeout.CancelAfter(TimeSpan.FromSeconds(80));

        // A turn ends either with calls to execute, a request for approval or a normal stop.
        for (int step = 0; step < 6; step++)
        {
            using var response = await ai.PostAsJsonAsync("agent/step", turns, timeout.Token);
            response.EnsureSuccessStatusCode();
            var calls = await response.Content.ReadFromJsonAsync<List<ToolCall>>(timeout.Token);
            if (calls == null || calls.Count > 3 || checks.Count + calls.Count > 7)
                throw new InvalidDataException();

            if (calls.Count == 0 || calls[0].Name == "save_recommendation")
            {
                if (!readGoals || sleep == null || exercise == null || calls.Count > 1)
                    throw new InvalidDataException();
                if (calls.Count == 0)
                    return new ReviewResult(sleep, exercise, checks, null, null, null);

                // Never execute a write on a model request. Hold the exact suggestion for this session.
                var proposal = Suggest(userId, calls[0].Habit, sleep, exercise);
                cache.Set((session, proposal.Id), proposal, TimeSpan.FromMinutes(10));
                return new ReviewResult(sleep, exercise, checks, proposal.Id, proposal.Category, proposal.Advice);
            }

            var results = new List<Observation>();
            foreach (var call in calls)
            {
                if (call.Name == "get_goals" && !readGoals)
                {
                    readGoals = true;
                    results.Add(new Observation(call, new { goals.SleepHours, goals.ExerciseMinutes }));
                    checks.Add("Personal goals");
                    continue;
                }

                if (call.Days is not (3 or 7)) throw new InvalidDataException();
                int days = call.Days.Value;
                var start = today.AddDays(1 - days);
                GoalCheck check;
                if (call.Name == "get_sleep_records")
                {
                    var rows = await summaries.SleepByDay(userId, start, today, timeout.Token);
                    sleep = check = new GoalCheck(goals.SleepHours, days,
                        rows.OrderBy(x => x.Key).Select(x => new DayValue(x.Key, x.Value)).ToList());
                    checks.Add($"Sleep · {days} days");
                }
                else if (call.Name == "get_exercise_records")
                {
                    var rows = await summaries.ExerciseByDay(userId, start, today, timeout.Token);
                    exercise = check = new GoalCheck(goals.ExerciseMinutes, days,
                        rows.OrderBy(x => x.Key).Select(x => new DayValue(x.Key, x.Value)).ToList());
                    checks.Add($"Exercise · {days} days");
                }
                else throw new InvalidDataException();

                // No dates, personal identifiers, notes or individual entries go to the model.
                results.Add(new Observation(call, new { check.LoggedDays, check.Average, check.DaysMet }));
            }
            turns.Add(results);
        }
        throw new InvalidDataException("Review did not finish.");
    }

    // The model chooses the habit. Only approved, non-medical wording is shown and stored.
    private static Recommendation Suggest(int userId, string? habit, GoalCheck sleep, GoalCheck exercise)
    {
        var (category, check, tip) = habit switch
        {
            "sleep_wind_down" => ("Sleep", sleep, "Try starting your wind-down routine 30 minutes earlier tonight."),
            "sleep_routine" => ("Sleep", sleep, "Choose a regular bedtime and set aside a quiet half hour before it."),
            "exercise_walk" => ("Exercise", exercise, "Try a short walk after lunch and log the minutes when you return."),
            "exercise_break" => ("Exercise", exercise, "Plan a movement break between two of your usual tasks tomorrow."),
            _ => throw new InvalidDataException()
        };
        if (check.LoggedDays < 3 || check.Average >= check.Goal)
            throw new InvalidDataException("This suggestion needs supporting records.");
        var unit = category == "Sleep" ? "h" : "min";
        return new Recommendation
        {
            Id = Guid.NewGuid().ToString("N"), UserId = userId, Category = category,
            Advice = FormattableString.Invariant($"You averaged {check.Average:0.##} {unit} over {check.LoggedDays} logged days against a goal of {check.Goal:0.##} {unit}. {tip}")
        };
    }
}
