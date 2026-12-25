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

// Authors: Junie
public sealed record UpdateMealRequest : MealRequest
{
    // A new Photo replaces the saved one. With neither set, the saved photo stays.
    public bool RemovePhoto { get; init; }
}
