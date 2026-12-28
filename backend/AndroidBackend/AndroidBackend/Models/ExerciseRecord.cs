// Author: f11620196-cell
using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace AndroidBackend.Models;

[Table("exercise_records")]
public class ExerciseRecord
{
    [Key]
    public int Id { get; set; }

    public int ProfileId { get; set; }

    [Column(TypeName = "date")]
    public DateOnly Date { get; set; }

    [Required]
    [MaxLength(100)]
    public string Activity { get; set; } = string.Empty;

    [Required]
    [Range(1, 1440)]
    public int ExerciseMinutes { get; set; }

    public string? Notes { get; set; }

    public bool Deleted { get; set; }

    public DateTime CreatedAt { get; set; }

    public DateTime UpdatedAt { get; set; }
}

