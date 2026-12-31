using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;

namespace AndroidBackend.Controllers;

// Author: Imran
[Authorize, ApiController, Route("api/agent")]
[ResponseCache(NoStore = true)]
public class AgentController(AgentService agent, WellnessDbContext db, IMemoryCache cache) : ControllerBase
{
    private string SessionId => User.FindFirst("jti")!.Value;

    [HttpPost("review")]
    public async Task<ActionResult<ReviewResult>> Review(ReviewRequest request, CancellationToken ct)
    {
        if (!db.IsConfigured) return StatusCode(503);
        try
        {
            return await agent.ReviewAsync(User.ProfileId(), SessionId, request, ct);
        }
        catch (OperationCanceledException) when (!ct.IsCancellationRequested) { return StatusCode(504); }
        catch (HttpRequestException e) when (e.StatusCode == System.Net.HttpStatusCode.FailedDependency)
        {
            return Problem(statusCode: 424, title: "Check the OpenRouter key on the AI server.");
        }
        catch (HttpRequestException e) when (e.StatusCode == System.Net.HttpStatusCode.TooManyRequests)
        {
            return Problem(statusCode: 429, title: "Free model request limit reached.");
        }
        catch (Exception e) when (e is HttpRequestException or InvalidDataException or System.Text.Json.JsonException)
        {
            return Problem(statusCode: 502, title: "The review could not be completed.");
        }
    }

    [HttpPost("proposals/{id}")]
    public async Task<IActionResult> Decide(string id, ReviewDecision decision, CancellationToken ct)
    {
        var key = (SessionId, id);
        if (!cache.TryGetValue(key, out Recommendation? item) || item == null || item.UserId != User.ProfileId())
            return NotFound();

        // A second tap cannot accept a dismissed or already accepted proposal.
        lock (item)
        {
            if (!cache.TryGetValue(key, out _)) return NotFound();
            cache.Remove(key);
        }
        if (decision.Approved)
        {
            item.SavedAtUtc = DateTime.UtcNow;
            db.Recommendations.Add(item);
            await db.SaveChangesAsync(ct);
        }
        return NoContent();
    }

    [HttpGet("recommendations")]
    public async Task<IActionResult> Saved(CancellationToken ct)
    {
        if (!db.IsConfigured) return StatusCode(503);
        int userId = User.ProfileId();
        var saved = await db.Recommendations.Where(r => r.UserId == userId)
            .OrderByDescending(r => r.SavedAtUtc)
            .Select(r => new { r.Category, r.Advice, r.SavedAtUtc })
            .ToListAsync(ct);
        return Ok(saved);
    }
}
