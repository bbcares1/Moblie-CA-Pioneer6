using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

// Author: Jia
public class SleepService(WellnessDbContext db)
{
    public bool IsConfigured => db.IsConfigured;

    private IQueryable<SleepRecord> ActiveRecords(int profileId) =>
        db.SleepRecords.Where(r => r.ProfileId == profileId && !r.Deleted);

    private static SleepRecordDto ToDto(SleepRecord record) => new()
    {
        Id = record.Id,
        ProfileId = record.ProfileId,
        Date = record.Date,
        SleepHours = record.SleepHours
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
        var now = DateTime.UtcNow;
        var record = new SleepRecord
        {
            ProfileId = profileId,
            Date = request.Date!.Value,
            SleepHours = request.SleepHours!.Value,
            CreatedAt = now,
            UpdatedAt = now
        };
        db.SleepRecords.Add(record);
        await db.SaveChangesAsync();
        return ToDto(record);
    }

    public async Task<SleepRecordDto?> UpdateAsync(int profileId, int id, SleepRequest request)
    {
        var record = await ActiveRecords(profileId).FirstOrDefaultAsync(r => r.Id == id);
        if (record == null) return null;

        record.Date = request.Date!.Value;
        record.SleepHours = request.SleepHours!.Value;
        record.UpdatedAt = DateTime.UtcNow;
        await db.SaveChangesAsync();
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
