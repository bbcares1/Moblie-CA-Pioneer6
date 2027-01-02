using AndroidBackend.DTOs;

namespace AndroidBackend.Services;

// Author: bbcares1
public sealed class ChatService(DailySummaryService summaries, PromptService prompts,
    IHttpClientFactory clients, ILogger<ChatService> log)
{
    public async Task<ChatResponse> AskAsync(int profileId, ChatRequest request, string id, CancellationToken ct)
    {
        var (today, week) = await summaries.LoadAsync(profileId, request.OffsetMinutes, 7, ct);
        var payload = new
        {
            system = prompts.Build(today, week, request.Goals),
            message = request.Message.Trim(),
            request.History,
            requestId = id
        };

        using var client = clients.CreateClient("FastAPI");
        if (client.BaseAddress?.IsLoopback != true)
            throw new HttpRequestException("Wellness chat requires a local AI service.");
        client.Timeout = TimeSpan.FromSeconds(85);
        using var response = await client.PostAsJsonAsync("chat", payload, ct);
        log.LogInformation("Chat {RequestId} AI service status {Status}", id, (int)response.StatusCode);
        response.EnsureSuccessStatusCode();
        var answer = await response.Content.ReadFromJsonAsync<ChatResponse>(ct);
        if (answer?.RequestId != id || string.IsNullOrWhiteSpace(answer.Reply) || answer.Reply.Length > 4000)
            throw new HttpRequestException("Invalid AI response.");
        return answer;
    }
}
