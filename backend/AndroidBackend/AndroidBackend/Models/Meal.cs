using System.ComponentModel.DataAnnotations.Schema;

namespace AndroidBackend.Models
{
    // Author: f11620196-cell
    public class Meal
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        [Column(TypeName = "date")]
        public DateOnly Date { get; set; }

        public string Name { get; set; } = string.Empty;

        public int Calories { get; set; }
    }
}
