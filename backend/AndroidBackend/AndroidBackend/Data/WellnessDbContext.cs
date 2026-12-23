using AndroidBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Data;

public class WellnessDbContext(DbContextOptions<WellnessDbContext> options) : DbContext(options)
{
    public DbSet<User> Users { get; set; }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<User>()
            .HasIndex(u => u.AccountNumber)
            .IsUnique();
    }
}
