using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

// Author: Tai Yu Ko
public sealed class UpdateProfileRequest
{
    [StringLength(100)]
    public string? DisplayName { get; set; }

    [Range(typeof(decimal), "50", "300")]
    public decimal? HeightCm { get; set; }

    [Range(typeof(decimal), "1", "500")]
    public decimal? WeightKg { get; set; }

    // Persistent daily goals
    [Range(typeof(decimal), "0.1", "24")]
    public decimal SleepGoalHours { get; set; } = 8.0m;

    [Range(1, 1440)]
    public int ExerciseGoalMinutes { get; set; } = 30;

    [Range(1, 99999)]
    public int NutritionGoalCalories { get; set; } = 2000;
}
