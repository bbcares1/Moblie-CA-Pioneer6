using AndroidBackend.Data;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

public sealed record DailySummary(DateOnly Date, double? SleepHours, int? ExerciseMinutes, int? Calories);
public sealed record SummaryPeriod(DateOnly Today, DailySummary[]? Days);

// Authors: bbcares1 and Imran
public sealed class DailySummaryService(WellnessDbContext db)
{
    // The agent can request just one metric. Home and Chat use the same daily totals.
    public Task<Dictionary<DateOnly, double>> SleepByDay(int profileId, DateOnly start, DateOnly today, CancellationToken ct) =>
        db.SleepRecords
            .Where(r => r.ProfileId == profileId && !r.Deleted && r.Date >= start && r.Date <= today)
            .GroupBy(r => r.Date)
            .Select(g => new { Date = g.Key, Hours = g.Sum(r => r.SleepHours) })
            .ToDictionaryAsync(r => r.Date, r => Math.Round(r.Hours, 2), ct);

    public Task<Dictionary<DateOnly, int>> ExerciseByDay(int profileId, DateOnly start, DateOnly today, CancellationToken ct) =>
        db.ExerciseRecords
            .Where(r => r.ProfileId == profileId && !r.Deleted && r.Date >= start && r.Date <= today)
            .GroupBy(r => r.Date)
            .Select(g => new { Date = g.Key, Minutes = g.Sum(r => r.ExerciseMinutes) })
            .ToDictionaryAsync(r => r.Date, r => r.Minutes, ct);

    // Both clients use the phone's calendar day. Only the server determines the authenticated profile.
    public async Task<SummaryPeriod> LoadAsync(int profileId, int offsetMinutes, int dayCount, CancellationToken ct)
    {
        var today = DateOnly.FromDateTime(DateTime.UtcNow.AddMinutes(offsetMinutes));
        if (!db.IsConfigured) return new(today, null);

        var start = today.AddDays(1 - dayCount);
        var sleep = await SleepByDay(profileId, start, today, ct);
        var exercise = await ExerciseByDay(profileId, start, today, ct);
        var meals = await db.Meals
            .Where(r => r.ProfileId == profileId && r.Date >= start && r.Date <= today)
            .GroupBy(r => r.Date)
            .Select(g => new { Date = g.Key, Calories = g.Sum(r => r.Calories) })
            .ToDictionaryAsync(r => r.Date, r => r.Calories, ct);

        // Keep empty days in order and distinguish an absent metric from a recorded zero.
        var days = new DailySummary[dayCount];
        for (var i = 0; i < dayCount; i++)
        {
            var date = start.AddDays(i);
            days[i] = new(date,
                sleep.TryGetValue(date, out var hours) ? hours : null,
                exercise.TryGetValue(date, out var minutes) ? minutes : null,
                meals.TryGetValue(date, out var calories) ? calories : null);
        }
        return new(today, days);
    }
}
