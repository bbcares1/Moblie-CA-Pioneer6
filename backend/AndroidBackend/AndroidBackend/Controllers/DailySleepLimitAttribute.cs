using AndroidBackend.Services;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.Filters;

namespace AndroidBackend.Controllers;

// Author: Jia
public sealed class DailySleepLimitAttribute : ExceptionFilterAttribute
{
    public override void OnException(ExceptionContext context)
    {
        if (context.Exception is not DailySleepLimitException limit) return;
        context.Result = new BadRequestObjectResult(new
        {
            code = "daily_sleep_limit",
            message = "Daily sleep cannot exceed 24 hours.",
            remainingHours = limit.RemainingHours
        });
        context.ExceptionHandled = true;
    }
}
