namespace AndroidBackend.DTOs;

public sealed class DashboardDto { }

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

public sealed class SleepDto { }

public sealed class ExerciseDto { }

public sealed class NutritionDto { }

public sealed class WellnessRecordDto { }

public sealed class GoalsDto { }
