using Microsoft.Extensions.Caching.Memory;                                                             // Ryan | Automatic expiry for local practice.
using System.Threading.Tasks;                                                                          // Return completed tasks for in-process lookups.

namespace AndroidBackend.Security;                                                                     // Stand-in while the database is unavailable.

public class MemorySessions(IMemoryCache cache) : IJwtSessions                                         // Ryan | Local sessions disappear when the API stops.
{                                                                                                      // Store just the profile ID for the lifetime of the token.
    public Task Add(string id, int profileId, DateTime expires)                                        // Register a fresh ID.
    {                                                                                                  // Separate JWT keys from unrelated cache entries.
        cache.Set("jwt:" + id, profileId, new DateTimeOffset(expires));                                // Drop the entry when the token expires.
        return Task.CompletedTask;                                                                     // No database call in this demo.
    }                                                                                                  // End of Add.

    public Task<bool> IsActive(string id, int profileId)                                               // Confirm the ID belongs to this profile.
    {                                                                                                  // An expired or removed entry is absent.
        return Task.FromResult(cache.TryGetValue("jwt:" + id, out int owner) && owner == profileId);   // Match both values.
    }                                                                                                  // End of IsActive.

    public Task Remove(string id)                                                                      // Log out the current device.
    {                                                                                                  // Other issued tokens have different IDs.
        cache.Remove("jwt:" + id);                                                                     // Future requests with this ID fail.
        return Task.CompletedTask;                                                                     // No database call needed.
    }                                                                                                  // End of Remove.
}                                                                                                      // End of MemorySessions.
