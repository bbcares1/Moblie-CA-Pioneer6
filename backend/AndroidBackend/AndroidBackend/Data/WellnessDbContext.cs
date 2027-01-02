using AndroidBackend.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Storage.ValueConversion;

namespace AndroidBackend.Data;

// Authors: Owen, f11620196-cell, Jia and Imran
public class WellnessDbContext(DbContextOptions<WellnessDbContext> options) : DbContext(options)
{
    public DbSet<SleepRecord> SleepRecords { get; set; }
    public DbSet<User> Users { get; set; }
    public DbSet<Meal> Meals { get; set; }
    public DbSet<UserProfile> UserProfiles { get; set; }
    public DbSet<ExerciseRecord> ExerciseRecords { get; set; }
    public DbSet<Recommendation> Recommendations { get; set; }

    public bool IsConfigured => !string.IsNullOrWhiteSpace(Database.GetConnectionString());

    // Jia and Imran. Lock the user before reading totals, even on a day with no entries.
    internal async Task LockProfileAsync(int profileId, CancellationToken ct = default)
    {
        await Database.SqlQuery<int>(
            $"SELECT UserId FROM users WHERE UserId = {profileId} FOR UPDATE").ToListAsync(ct);
    }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<User>()
            .HasIndex(u => u.AccountNumber)
            .IsUnique();

        // MySQL returns DATE as DateTime. Keep calendar dates in the API.
        var mysqlDate = new ValueConverter<DateOnly, DateTime>(
            date => date.ToDateTime(TimeOnly.MinValue),
            value => DateOnly.FromDateTime(value));

        modelBuilder.Entity<SleepRecord>()
            .Property(r => r.Date).HasConversion(mysqlDate);

        modelBuilder.Entity<Meal>()
            .Property(m => m.Date).HasConversion(mysqlDate);

        modelBuilder.Entity<ExerciseRecord>()
            .Property(e => e.Date).HasConversion(mysqlDate);

        modelBuilder.Entity<SleepRecord>()
            .HasOne<User>().WithMany().HasForeignKey(r => r.ProfileId)
            .OnDelete(DeleteBehavior.Restrict);

        modelBuilder.Entity<Meal>()
            .HasOne<User>().WithMany().HasForeignKey(m => m.ProfileId)
            .OnDelete(DeleteBehavior.Restrict);

        modelBuilder.Entity<UserProfile>(entity =>
        {
            entity.ToTable("user_profiles");

            entity.HasKey(p => p.ProfileId);

            entity.Property(p => p.HeightCm)
                .HasPrecision(5, 2);

            entity.Property(p => p.WeightKg)
                .HasPrecision(5, 2);

            // Persistent daily goals
            entity.Property(p => p.SleepGoalHours)
                .HasPrecision(4, 1)
                .HasDefaultValue(8.0m);

            entity.Property(p => p.ExerciseGoalMinutes)
                .HasDefaultValue(30);

            entity.Property(p => p.NutritionGoalCalories)
                .HasDefaultValue(2000);

            entity.HasOne<User>()
                .WithOne()
                .HasForeignKey<UserProfile>(p => p.UserId)
                .OnDelete(DeleteBehavior.Restrict);
        });

        modelBuilder.Entity<ExerciseRecord>()
            .HasOne<User>().WithMany().HasForeignKey(e => e.ProfileId)
            .OnDelete(DeleteBehavior.Restrict);

        modelBuilder.Entity<Recommendation>()
            .HasOne<User>().WithMany().HasForeignKey(r => r.UserId)
            .OnDelete(DeleteBehavior.Restrict);
    }
}
