// Author: f11620196-cell
using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

public class ExerciseService
{
    private readonly WellnessDbContext _context;

    public ExerciseService(WellnessDbContext context)
    {
        _context = context;
    }

    public async Task<List<ExerciseRecordDto>> GetExercisesAsync(int profileId)
    {
        return await _context.ExerciseRecords
            .Where(e => e.ProfileId == profileId && !e.Deleted)
            .OrderByDescending(e => e.Date)
            .Select(e => new ExerciseRecordDto
            {
                Id = e.Id,
                ProfileId = e.ProfileId,
                Date = e.Date,
                Activity = e.Activity,
                ExerciseMinutes = e.ExerciseMinutes,
                Notes = e.Notes,
                Deleted = e.Deleted
            })
            .ToListAsync();
    }

    public async Task<ExerciseRecordDto?> GetExerciseByIdAsync(
        int id, int profileId)
    {
        return await _context.ExerciseRecords
            .Where(e =>
                e.Id == id &&
                e.ProfileId == profileId &&
                !e.Deleted)
            .Select(e => new ExerciseRecordDto
            {
                Id = e.Id,
                ProfileId = e.ProfileId,
                Date = e.Date,
                Activity = e.Activity,
                ExerciseMinutes = e.ExerciseMinutes,
                Notes = e.Notes,
                Deleted = e.Deleted
            })
            .FirstOrDefaultAsync();
    }



    public async Task<ExerciseRecordDto> CreateExerciseAsync(
    int profileId,
    ExerciseCreateRequest request)
    {
        var record = new ExerciseRecord
        {
            ProfileId = profileId,
            Date = request.Date,
            Activity = request.Activity,
            ExerciseMinutes = request.ExerciseMinutes,
            Notes = request.Notes,
            Deleted = false,
            CreatedAt = DateTime.UtcNow,
            UpdatedAt = DateTime.UtcNow
        };

        _context.ExerciseRecords.Add(record);
        await _context.SaveChangesAsync();

        return new ExerciseRecordDto
        {
            Id = record.Id,
            ProfileId = record.ProfileId,
            Date = record.Date,
            Activity = record.Activity,
            ExerciseMinutes = record.ExerciseMinutes,
            Notes = record.Notes,
            Deleted = record.Deleted
        };
    }


    public async Task<ExerciseRecordDto?> UpdateExerciseAsync(
    int id,
    int profileId,
    ExerciseUpdateRequest request)
    {
        var record = await _context.ExerciseRecords
            .FirstOrDefaultAsync(e =>
                e.Id == id &&
                e.ProfileId == profileId &&
                !e.Deleted);

        if (record == null)
        {
            return null;
        }

        record.Date = request.Date;
        record.Activity = request.Activity;
        record.ExerciseMinutes = request.ExerciseMinutes;
        record.Notes = request.Notes;
        record.UpdatedAt = DateTime.UtcNow;

        await _context.SaveChangesAsync();

        return new ExerciseRecordDto
        {
            Id = record.Id,
            ProfileId = record.ProfileId,
            Date = record.Date,
            Activity = record.Activity,
            ExerciseMinutes = record.ExerciseMinutes,
            Notes = record.Notes,
            Deleted = record.Deleted
        };
    }
    public async Task<bool> DeleteExerciseAsync(int id, int profileId)
    {
        var record = await _context.ExerciseRecords
            .FirstOrDefaultAsync(e =>
                e.Id == id &&
                e.ProfileId == profileId &&
                !e.Deleted);

        if (record == null)
        {
            return false;
        }

        record.Deleted = true;
        record.UpdatedAt = DateTime.UtcNow;

        await _context.SaveChangesAsync();

        return true;
    }
}

