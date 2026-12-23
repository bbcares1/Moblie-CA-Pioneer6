namespace AndroidBackend.DTOs
{
    // Author: f11620196-cell
    public class ExerciseRecordDto
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        public DateOnly Date { get; set; }

        public string? Activity { get; set; }

        public int? ExerciseMinutes { get; set; }

        public string? Notes { get; set; }

        public bool Deleted { get; set; }
    }
}
