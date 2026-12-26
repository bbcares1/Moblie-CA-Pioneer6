// Author: f11620196-cell
using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs
{
    public class ExerciseRecordDto
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        public DateOnly Date { get; set; }

        [MaxLength(100)]
        public string? Activity { get; set; }

        [Range(0, 1440)]
        public int? ExerciseMinutes { get; set; }

        [MaxLength(500)]
        public string? Notes { get; set; }

        public bool Deleted { get; set; }
    }
}
