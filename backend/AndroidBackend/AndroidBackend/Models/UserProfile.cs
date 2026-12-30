namespace AndroidBackend.Models;

// Author: Tai Yu Ko
public class UserProfile
{
    public int ProfileId { get; set; }

    // Foreign Key referencing User.UserId
    public int UserId { get; set; }

    public string? DisplayName { get; set; }

    public decimal? HeightCm { get; set; }

    public decimal? WeightKg { get; set; }

    // Persistent daily goals
    public decimal SleepGoalHours { get; set; } = 8.0m;

    public int ExerciseGoalMinutes { get; set; } = 30;

    public int NutritionGoalCalories { get; set; } = 2000;

    public DateTime UpdatedAt { get; set; } = DateTime.UtcNow;
}
