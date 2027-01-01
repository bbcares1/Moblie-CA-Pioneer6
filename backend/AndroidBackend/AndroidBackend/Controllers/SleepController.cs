using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

// Author: Jia
[ApiController]
[DailySleepLimit]
[Authorize]
[ResponseCache(NoStore = true)]
[Route("api/[controller]")]
public class SleepController(SleepService service) : ControllerBase
{
    private ObjectResult DatabaseUnavailable() =>
        Problem(statusCode: 503, title: "Database connection is not configured.");

    [HttpGet]
    public async Task<IActionResult> List()
    {
        if (!service.IsConfigured) return DatabaseUnavailable();
        return Ok(await service.ListAsync(User.ProfileId()));
    }

    [HttpGet("{id:int}")]
    public async Task<IActionResult> Get(int id)
    {
        if (!service.IsConfigured) return DatabaseUnavailable();
        var record = await service.GetAsync(User.ProfileId(), id);
        return record == null ? NotFound() : Ok(record);
    }

    [HttpPost]
    public async Task<IActionResult> Create(SleepRequest request)
    {
        if (!service.IsConfigured) return DatabaseUnavailable();
        var record = await service.CreateAsync(User.ProfileId(), request);
        return CreatedAtAction(nameof(Get), new { id = record.Id }, record);
    }

    [HttpPut("{id:int}")]
    public async Task<IActionResult> Update(int id, SleepRequest request)
    {
        if (!service.IsConfigured) return DatabaseUnavailable();
        var record = await service.UpdateAsync(User.ProfileId(), id, request);
        return record == null ? NotFound() : Ok(record);
    }

    [HttpDelete("{id:int}")]
    public async Task<IActionResult> Delete(int id)
    {
        if (!service.IsConfigured) return DatabaseUnavailable();
        return await service.DeleteAsync(User.ProfileId(), id) ? NoContent() : NotFound();
    }
}
