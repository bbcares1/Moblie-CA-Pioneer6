namespace AndroidBackend.DTOs;

// Author: Junie
public sealed record UpdateMealRequest : MealRequest
{
    // A new Photo replaces the saved one. With neither set, the saved photo stays.
    public bool RemovePhoto { get; init; }
}
