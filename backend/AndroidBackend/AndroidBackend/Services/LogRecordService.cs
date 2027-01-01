using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;

namespace AndroidBackend.Services;

// Authors: Junie and Jia
public class LogRecordService(
    WellnessDbContext db,
    ExerciseService exerciseService,
    SleepService sleepService)
{
    private const string DefaultActivity = "Exercise";

    public bool IsConfigured => db.IsConfigured;

    public async Task<bool> SaveAsync(
        int profileId,
        LogRecordRequest data,
        CancellationToken ct)
    {
        var date = data.Date!.Value;

        await using var transaction = data.SleepHours.HasValue
            ? await db.Database.BeginTransactionAsync(ct) : null;
        if (data.SleepHours is double sleepHours)
        {
            await sleepService.LockProfileAsync(profileId, ct);
            await sleepService.ValidateDailyLimitAsync(profileId, date, sleepHours, ct: ct);
        }

        // Validate the daily Exercise total before adding ANY records.
        // This prevents partial saves when Exercise exceeds the daily limit.
        if (data.ExerciseMinutes is { } minutes)
        {
            var exceedsLimit = await exerciseService.ExceedsDailyLimitAsync(
                profileId,
                date,
                minutes
            );

            if (exceedsLimit)
            {
                return false;
            }
        }

        var now = DateTime.UtcNow;

        if (data.SleepHours is { } hours)
        {
            db.SleepRecords.Add(new SleepRecord
            {
                ProfileId = profileId,
                Date = date,
                SleepHours = hours,
                CreatedAt = now,
                UpdatedAt = now
            });
        }

        if (data.ExerciseMinutes is { } exerciseMinutes)
        {
            db.ExerciseRecords.Add(new ExerciseRecord
            {
                ProfileId = profileId,
                Date = date,
                Activity = DefaultActivity,
                ExerciseMinutes = exerciseMinutes,
                CreatedAt = now,
                UpdatedAt = now
            });
        }

        if (data.Calories is { } calories)
        {
            db.Meals.Add(new Meal
            {
                ProfileId = profileId,
                Date = date,
                Calories = calories
            });
        }

        await db.SaveChangesAsync(ct);
        if (transaction != null) await transaction.CommitAsync(ct);

        return true;
    }
}
