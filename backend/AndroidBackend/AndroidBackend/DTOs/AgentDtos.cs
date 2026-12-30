using System.ComponentModel.DataAnnotations;
using System.Text.Json.Serialization;

namespace AndroidBackend.DTOs;

// Author: Imran. Goals come from the active Android profile, never the account ID.
[JsonUnmappedMemberHandling(JsonUnmappedMemberHandling.Disallow)]
public sealed class ReviewRequest
{
    [Range(0.1, 24)] public required double SleepHours { get; init; }
    [Range(1, 1440)] public required int ExerciseMinutes { get; init; }
    [Range(-840, 840)] public required int OffsetMinutes { get; init; }
}

// Author: Imran
public sealed record ToolCall(string Id, string Name, int? Days, string? Habit);
// Author: Imran
public sealed record Observation(ToolCall Call, object Result);
// Author: Imran
public sealed record DayValue(DateOnly Date, double Value);
// Author: Imran
public sealed record GoalCheck(double Goal, int Days, List<DayValue> Records)
{
    public int LoggedDays => Records.Count;
    public double? Average => LoggedDays == 0 ? null : Math.Round(Records.Average(r => r.Value), 2);
    public int DaysMet => Records.Count(r => r.Value >= Goal);
}

// Author: Imran
public sealed record ReviewResult(GoalCheck Sleep, GoalCheck Exercise, List<string> Checks,
    string? ProposalId, string? Category, string? Advice);

// Author: Imran
[JsonUnmappedMemberHandling(JsonUnmappedMemberHandling.Disallow)]
public sealed class ReviewDecision
{
    public required bool Approved { get; init; }
}
