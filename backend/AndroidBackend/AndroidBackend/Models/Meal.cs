using System.ComponentModel.DataAnnotations.Schema;

namespace AndroidBackend.Models
{
    // Authors: f11620196-cell and Junie
    [Table("meal_records")]
    public class Meal
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        [Column(TypeName = "date")]
        public DateOnly Date { get; set; }

        public string Name { get; set; } = string.Empty;

        public int Calories { get; set; }

        [Column(TypeName = "varchar(20)")]
        public string? MealType { get; set; }

        public string? Notes { get; set; }

        [Column(TypeName = "mediumblob")]
        public byte[]? Photo { get; set; }
    }
}