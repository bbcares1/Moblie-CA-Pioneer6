namespace AndroidBackend.Security;

public interface IJwtSessions  // Author: Ryan
{
    Task Add(string id, int profileId, DateTime expires);
    Task<bool> IsActive(string id, int profileId);
    Task Remove(string id);
}
