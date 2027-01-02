namespace AndroidBackend.DTOs;

// Authors: Tai Yu Ko and f11620196-cell
public sealed class ProfileDto
{
    public int ProfileId { get; set; }

    public string? DisplayName { get; set; }

    public decimal? HeightCm { get; set; }

    public decimal? WeightKg { get; set; }

    // Persistent daily goals
    public decimal SleepGoalHours { get; set; }

    public int ExerciseGoalMinutes { get; set; }

    public int NutritionGoalCalories { get; set; }
}
