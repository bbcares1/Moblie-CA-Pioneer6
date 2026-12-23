

using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers
{

    [ApiController]
    [Route("api/[controller]")]
    public class CheckController : ControllerBase
    {
        [HttpGet("test")]
        public IActionResult Test()
        {
            return Ok(new
            {
                success = true,
                message = "Backend is working"
            });
        }
    }
}
