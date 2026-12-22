namespace WellnessRetrieveAPI.DTOs
{
    public class MealDto
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        public DateTime Date { get; set; }

        public string Name { get; set; } = string.Empty;

        public int Calories { get; set; }
    }
}
