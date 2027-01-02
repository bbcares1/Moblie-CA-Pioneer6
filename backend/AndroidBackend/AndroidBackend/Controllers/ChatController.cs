using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

// Author: bbcares1
[Authorize, ApiController, Route("api/chat")]
[ResponseCache(NoStore = true)]
public sealed class ChatController(ChatService chat) : ControllerBase
{
    [HttpPost, RequestSizeLimit(128 * 1024)]
    public async Task<ActionResult<ChatResponse>> Ask(ChatRequest request, CancellationToken ct)
    {
        if (request.History.Any(turn => turn is null)) return BadRequest();
        var id = HttpContext.TraceIdentifier;
        Response.Headers["X-Request-Id"] = id;
        try
        {
            return Ok(await chat.AskAsync(User.ProfileId(), request, id, ct));
        }
        catch (OperationCanceledException) when (!ct.IsCancellationRequested)
        {
            return Problem(statusCode: 504, title: "Chat timed out.");
        }
        catch (HttpRequestException e)
        {
            return Problem(statusCode: e.StatusCode == System.Net.HttpStatusCode.GatewayTimeout ? 504 : 502,
                title: "Wellness AI is unavailable.");
        }
        catch (System.Text.Json.JsonException)
        {
            return Problem(statusCode: 502, title: "Invalid AI response.");
        }
        catch (System.Data.Common.DbException)
        {
            return Problem(statusCode: 503, title: "Saved records are unavailable.");
        }
    }
}
