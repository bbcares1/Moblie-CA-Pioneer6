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

    public decimal? SleepGoalHours { get; set; }

    public int? ExerciseGoalMinutes { get; set; }

    public int? CalorieGoalKcal { get; set; }

    public DateTime UpdatedAt { get; set; } = DateTime.UtcNow;
}