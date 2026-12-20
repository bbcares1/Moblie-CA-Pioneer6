namespace AndroidBackend.Security;                          // Ryan | Use the same JWT flow with either session store.

public interface IJwtSessions                               // Ryan | Each login owns one session, identified by the JWT ID.
{                                                           // Never store the raw bearer token.
    Task Add(string id, int profileId, DateTime expires);   // Login registers a session.
    Task<bool> IsActive(string id, int profileId);          // A protected request checks the owner and expiry.
    Task Remove(string id);                                 // Logout invalidates only the current login.
}                                                           // End of IJwtSessions.
