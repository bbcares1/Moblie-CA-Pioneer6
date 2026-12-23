namespace AndroidBackend.DTOs
{
    // Author: f11620196-cell
    public class MealDto
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        public DateOnly Date { get; set; }

        public string Name { get; set; } = string.Empty;

        public int Calories { get; set; }
    }
}
