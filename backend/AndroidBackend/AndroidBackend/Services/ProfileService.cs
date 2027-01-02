using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

// Authors: Tai Yu Ko and f11620196-cell
public class ProfileService(WellnessDbContext db)
{
    // Retrieve the profile of the signed-in user.
    public async Task<ProfileDto?> GetProfileAsync(int userId)
    {
        return await db.UserProfiles
            .Where(p => p.UserId == userId)
            .Select(p => new ProfileDto
            {
                ProfileId = p.ProfileId,
                DisplayName = p.DisplayName,
                HeightCm = p.HeightCm,
                WeightKg = p.WeightKg,
                SleepGoalHours = p.SleepGoalHours,
                ExerciseGoalMinutes = p.ExerciseGoalMinutes,
                NutritionGoalCalories = p.NutritionGoalCalories
            })
            .FirstOrDefaultAsync();
    }

    // Create or update the profile of the signed-in user.
    public async Task<ProfileDto> SaveProfileAsync(
        int userId,
        UpdateProfileRequest request)
    {
        var profile = await db.UserProfiles
            .FirstOrDefaultAsync(p => p.UserId == userId);

        if (profile == null)
        {
            profile = new UserProfile
            {
                UserId = userId
            };

            db.UserProfiles.Add(profile);
        }

        profile.DisplayName = request.DisplayName?.Trim();
        profile.HeightCm = request.HeightCm;
        profile.WeightKg = request.WeightKg;

        // Save persistent daily goals.
        profile.SleepGoalHours = request.SleepGoalHours;
        profile.ExerciseGoalMinutes = request.ExerciseGoalMinutes;
        profile.NutritionGoalCalories = request.NutritionGoalCalories;

        profile.UpdatedAt = DateTime.UtcNow;

        await db.SaveChangesAsync();

        return new ProfileDto
        {
            ProfileId = profile.ProfileId,
            DisplayName = profile.DisplayName,
            HeightCm = profile.HeightCm,
            WeightKg = profile.WeightKg,
            SleepGoalHours = profile.SleepGoalHours,
            ExerciseGoalMinutes = profile.ExerciseGoalMinutes,
            NutritionGoalCalories = profile.NutritionGoalCalories
        };
    }
}
