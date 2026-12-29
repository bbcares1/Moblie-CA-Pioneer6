// Author: f11620196-cell
using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

public class ExerciseUpdateRequest
{
    [Required]
    public DateOnly? Date { get; set; }

    [Required]
    [MaxLength(100)]
    public string Activity { get; set; } = string.Empty;

    [Required]
    [Range(1, 1440)]
    public int ExerciseMinutes { get; set; }

    [MaxLength(500)]
    public string? Notes { get; set; }
}

