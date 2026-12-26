using System.ComponentModel.DataAnnotations.Schema;

namespace AndroidBackend.Models;

// Author: Jia
[Table("sleep_records")]
public class SleepRecord
{
    public int Id { get; set; }
    public int ProfileId { get; set; }

    [Column(TypeName = "date")]
    public DateOnly Date { get; set; }

    public double SleepHours { get; set; }
    public bool Deleted { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }
}
