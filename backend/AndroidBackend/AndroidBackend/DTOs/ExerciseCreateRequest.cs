// Author: f11620196-cell
using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

public class ExerciseCreateRequest
{
    [Required]
    public DateOnly? Date { get; set; }

    [MaxLength(100)]
    public string? Activity { get; set; }

    [Required]
    [Range(1, 1440)]
    public int ExerciseMinutes { get; set; }

    [MaxLength(500)]
    public string? Notes { get; set; }
}

