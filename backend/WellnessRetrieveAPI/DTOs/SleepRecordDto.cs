namespace WellnessRetrieveAPI.DTOs
{
    public class SleepRecordDto
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        public DateTime Date { get; set; }

        public double? SleepHours { get; set; }

        public string? Notes { get; set; }

        public bool Deleted { get; set; }
    }
}
