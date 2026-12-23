
using Microsoft.EntityFrameworkCore;
using WellnessRetrieveAPI.Models;

namespace WellnessRetrieveAPI.Data
{
    public class WellnessDbContext : DbContext
    {
        public WellnessDbContext(DbContextOptions<WellnessDbContext> options)
            : base(options)
        {
        }

        public DbSet<WellnessRecord> Records { get; set; }

        public DbSet<Meal> Meals { get; set; }
    }
}
