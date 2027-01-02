using System.ComponentModel.DataAnnotations;
using System.Text.Json.Serialization;

namespace AndroidBackend.DTOs;

// Identity and saved records are always resolved on the server.
// Author: bbcares1
[JsonUnmappedMemberHandling(JsonUnmappedMemberHandling.Disallow)]
public sealed class ChatRequest
{
    [Required, MaxLength(1000)] public required string Message { get; init; }
    [Range(-840, 840)] public required int OffsetMinutes { get; init; }
    [Required] public required ChatGoals Goals { get; init; }
    [Required, MaxLength(5)] public ChatTurn[] History { get; init; } = [];
}

// Author: bbcares1
public sealed class ChatGoals
{
    [Range(0.1, 24)] public double SleepHours { get; init; }
    [Range(1, 1440)] public int ExerciseMinutes { get; init; }
    [Range(1, 99999)] public int Calories { get; init; }
}

// Author: bbcares1
public sealed class ChatTurn
{
    [Required, MaxLength(1000)] public required string Question { get; init; }
    [Required, MaxLength(4000)] public required string Reply { get; init; }
}

// Author: bbcares1
public sealed record ChatResponse(string Reply, string RequestId);
