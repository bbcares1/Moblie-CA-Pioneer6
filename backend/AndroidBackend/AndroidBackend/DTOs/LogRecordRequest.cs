using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

// Author: Junie
public sealed record LogRecordRequest : IValidatableObject
{
    [Required]
    public DateOnly? Date { get; init; }

    [Range(0.1, 24.0)]
    public double? SleepHours { get; init; }

    [Range(1, 1440)]
    public int? ExerciseMinutes { get; init; }

    [Range(1, 99999)]
    public int? Calories { get; init; }

    public IEnumerable<ValidationResult> Validate(ValidationContext validationContext)
    {
        if (SleepHours == null && ExerciseMinutes == null && Calories == null)
            yield return new ValidationResult("Enter sleep, exercise or calories.");
    }
}