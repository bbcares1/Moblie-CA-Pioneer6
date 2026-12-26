using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

// Author: Jia
public class SleepRequest
{
    [Required]
    public DateOnly? Date { get; set; }

    [Required]
    [Range(0.0, 24.0)]
    public double? SleepHours { get; set; }
}
