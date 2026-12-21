using Microsoft.Extensions.Caching.Memory;
using System.Threading.Tasks;

namespace AndroidBackend.Security;

public class MemorySessions(IMemoryCache cache) : IJwtSessions  // Author: Ryan
{
    public Task Add(string id, int profileId, DateTime expires)
    {
        cache.Set("jwt:" + id, profileId, new DateTimeOffset(expires));
        return Task.CompletedTask;
    }

    public Task<bool> IsActive(string id, int profileId)
    {
        return Task.FromResult(cache.TryGetValue("jwt:" + id, out int owner) && owner == profileId);
    }

    public Task Remove(string id)
    {
        cache.Remove("jwt:" + id);
        return Task.CompletedTask;
    }
}
