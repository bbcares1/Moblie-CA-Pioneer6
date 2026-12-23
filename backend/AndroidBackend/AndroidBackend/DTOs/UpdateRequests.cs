using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

// Author: Jia
public sealed record UpdateSleepRequest
{
    [Required]
    public DateOnly? Date { get; init; }

    [Required, Range(0d, 24d)]
    public double? SleepHours { get; init; }
}

// Author: Jia
public sealed record UpdateExerciseRequest
{
    [Required]
    public DateOnly? Date { get; init; }

    [Required]
    public string Activity { get; init; } = string.Empty;

    [Required, Range(1, int.MaxValue)]
    public int? ExerciseMinutes { get; init; }
}

// Author: Jia
public sealed record UpdateMealRequest
{
    [Required]
    public DateOnly? Date { get; init; }

    [Required]
    public string Name { get; init; } = string.Empty;

    [Required, Range(0, int.MaxValue)]
    public int? Calories { get; init; }
}
