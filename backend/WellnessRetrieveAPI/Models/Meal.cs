using System.ComponentModel.DataAnnotations.Schema;

namespace WellnessRetrieveAPI.Models
{
    public class Meal
    {
        public int Id { get; set; }

        public int ProfileId { get; set; }

        [Column(TypeName = "date")]
        public DateTime Date { get; set; }

        public string Name { get; set; } = string.Empty;

        public int Calories { get; set; }
    }
}
