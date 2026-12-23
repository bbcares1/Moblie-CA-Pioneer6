using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Data;

// Author: Jia
public sealed class UpdateDbContext(DbContextOptions<UpdateDbContext> options) : DbContext(options)
{
    internal DbSet<UpdateRecord> Records => Set<UpdateRecord>();
    internal DbSet<UpdateMeal> Meals => Set<UpdateMeal>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.Entity<UpdateRecord>().ToTable("Records", t => t.ExcludeFromMigrations());
        modelBuilder.Entity<UpdateMeal>().ToTable("Meals", t => t.ExcludeFromMigrations());
    }
}

// Author: Jia
internal sealed class UpdateRecord
{
    public int Id { get; set; }
    public int ProfileId { get; set; }
    public DateOnly Date { get; set; }
    public double? SleepHours { get; set; }
    public string? Activity { get; set; }
    public int? ExerciseMinutes { get; set; }
    public bool Deleted { get; set; }
}

// Author: Jia
internal sealed class UpdateMeal
{
    public int Id { get; set; }
    public int ProfileId { get; set; }
    public DateOnly Date { get; set; }
    public string Name { get; set; } = string.Empty;
    public int Calories { get; set; }
}
