using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

// Author: Jia
public sealed class DailySleepLimitException(decimal remainingHours) : Exception
{
    public decimal RemainingHours { get; } = remainingHours;
}

public class SleepService(WellnessDbContext db)
{
    public bool IsConfigured => db.IsConfigured;

    private IQueryable<SleepRecord> ActiveRecords(int profileId) =>
        db.SleepRecords.Where(r => r.ProfileId == profileId && !r.Deleted);

    // Both entry points hold the same user lock until SaveChanges commits.
    // Lock before reading so two simultaneous saves cannot spend the same hours.
    internal async Task LockProfileAsync(int profileId, CancellationToken ct = default)
    {
        await db.Database.SqlQuery<int>(
            $"SELECT UserId FROM users WHERE UserId = {profileId} FOR UPDATE").ToListAsync(ct);
    }

    internal async Task ValidateDailyLimitAsync(int profileId, DateOnly date, double hours,
        int? excludeId = null, CancellationToken ct = default)
    {
        var records = ActiveRecords(profileId).Where(r => r.Date == date);
        if (excludeId is int id) records = records.Where(r => r.Id != id);

        // Sum decimal hours so 0.1 + 0.2 + 23.7 is accepted at the boundary.
        var values = await records.Select(r => r.SleepHours).ToListAsync(ct);
        var remaining = 24m - values.Sum(value => (decimal)value);
        if ((decimal)hours > remaining)
            throw new DailySleepLimitException(Math.Max(0m, remaining));
    }

    private static string? CleanNotes(string? value) =>
        string.IsNullOrWhiteSpace(value) ? null : value.Trim();

    private static SleepRecordDto ToDto(SleepRecord record) => new()
    {
        Id = record.Id,
        ProfileId = record.ProfileId,
        Date = record.Date,
        SleepHours = record.SleepHours,
        Notes = record.Notes
    };

    public async Task<List<SleepRecordDto>> ListAsync(int profileId)
    {
        var records = await ActiveRecords(profileId).AsNoTracking()
            .OrderByDescending(r => r.Date).ThenByDescending(r => r.Id)
            .ToListAsync();
        return records.Select(ToDto).ToList();
    }

    public async Task<SleepRecordDto?> GetAsync(int profileId, int id)
    {
        var record = await ActiveRecords(profileId).AsNoTracking()
            .FirstOrDefaultAsync(r => r.Id == id);
        return record == null ? null : ToDto(record);
    }

    public async Task<SleepRecordDto> CreateAsync(int profileId, SleepRequest request)
    {
        await using var transaction = await db.Database.BeginTransactionAsync();
        await LockProfileAsync(profileId);
        await ValidateDailyLimitAsync(profileId, request.Date!.Value, request.SleepHours!.Value);
        var now = DateTime.UtcNow;
        var record = new SleepRecord
        {
            ProfileId = profileId,
            Date = request.Date!.Value,
            SleepHours = request.SleepHours!.Value,
            Notes = CleanNotes(request.Notes),
            CreatedAt = now,
            UpdatedAt = now
        };
        db.SleepRecords.Add(record);
        await db.SaveChangesAsync();
        await transaction.CommitAsync();
        return ToDto(record);
    }

    public async Task<SleepRecordDto?> UpdateAsync(int profileId, int id, SleepRequest request)
    {
        await using var transaction = await db.Database.BeginTransactionAsync();
        await LockProfileAsync(profileId);
        var record = await ActiveRecords(profileId).FirstOrDefaultAsync(r => r.Id == id);
        if (record == null) return null;
        await ValidateDailyLimitAsync(profileId, request.Date!.Value, request.SleepHours!.Value, id);

        record.Date = request.Date!.Value;
        record.SleepHours = request.SleepHours!.Value;
        // Older clients omit notes. An explicit empty string clears the note.
        if (request.Notes != null) record.Notes = CleanNotes(request.Notes);
        record.UpdatedAt = DateTime.UtcNow;
        await db.SaveChangesAsync();
        await transaction.CommitAsync();
        return ToDto(record);
    }

    public async Task<bool> DeleteAsync(int profileId, int id)
    {
        var record = await ActiveRecords(profileId).FirstOrDefaultAsync(r => r.Id == id);
        if (record == null) return false;

        record.Deleted = true;
        record.UpdatedAt = DateTime.UtcNow;
        await db.SaveChangesAsync();
        return true;
    }
}
