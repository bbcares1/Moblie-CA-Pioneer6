namespace AndroidBackend.DTOs
{
    // Author: Junie
    public class MealDto
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        public DateOnly Date { get; set; }

        public string? Name { get; set; }

        public int Calories { get; set; }

        public string? MealType { get; set; }

        public string? Notes { get; set; }

        public bool HasPhoto { get; set; }
    }
}
