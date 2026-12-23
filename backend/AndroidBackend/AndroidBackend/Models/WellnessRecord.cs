using System.ComponentModel.DataAnnotations.Schema;

namespace AndroidBackend.Models
{
    // Author: f11620196-cell
    public class WellnessRecord
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        [Column(TypeName = "date")]
        public DateOnly Date { get; set; }

        public double? SleepHours { get; set; }

        public string? Activity { get; set; }

        public int? ExerciseMinutes { get; set; }

        public string? Notes { get; set; }

        public bool Deleted { get; set; }
    }
}
