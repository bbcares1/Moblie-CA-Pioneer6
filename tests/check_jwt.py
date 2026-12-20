"""Ryan | Run against a private instance of JwtDemo using Python 3.10+ and .NET 10."""             # No external Python packages.
import json                                                                                        # Encode the two login fields.
import os                                                                                          # Configure just the child process.
import re                                                                                          # Read temporary credentials without printing them.
import subprocess                                                                                  # Build and run the test host.
import time                                                                                        # Let a short-lived test token expire.
from http.client import HTTPConnection                                                             # Use a loopback connection only.
from pathlib import Path                                                                           # Find the project from any directory.

demo = Path(__file__).resolve().parents[1] / "backend/AndroidBackend/JwtDemo"                      # Keep test logins separate from the team API.


def check(port, method, path, expected, token=None, data=None):                                    # Send a request and check its HTTP status.
    headers = {"Content-Type": "application/json"}                                                 # The same payload format as Retrofit.
    if token:                                                                                      # Anonymous checks intentionally omit the header.
        headers["Authorization"] = "Bearer " + token                                               # Never print the token.
    body = json.dumps(data) if data else None                                                      # Only login needs a body.
    connection = HTTPConnection("127.0.0.1", port, timeout=10)                                     # Private demo instance.
    try:                                                                                           # Read the complete response before disconnecting.
        connection.request(method, "/api/auth/" + path, body, headers)                             # Use the workshop route prefix.
        response = connection.getresponse()                                                        # Check the actual server status.
        raw = response.read()                                                                      # Tests never echo response bodies.
        if response.status != expected:                                                            # Fail even if Python assertions are disabled.
            raise AssertionError(f"{method} {path}: expected {expected}, got {response.status}")   # No credentials in errors.
        return json.loads(raw) if raw and expected == 200 else None                                # Ignore error pages and 204 responses.
    finally:                                                                                       # Always release sockets.
        connection.close()                                                                         # End the request.


def run_tests(port, passwords, expiry):                                                            # Test both denial and success.
    def login(name):                                                                               # Use a password generated for this run.
        data = {"username": name, "password": passwords[name]}                                     # Roles never come from the app.
        return check(port, "POST", "login", 200, data=data)["token"]                               # Save only in this process.

    first = login("student1")                                                                      # Get a real token from the .NET host.
    if expiry:                                                                                     # Use a separate host for a fast expiry check.
        check(port, "GET", "me", 200, first)                                                       # Valid before expiry.
        time.sleep(4)                                                                              # This test host issues tokens for three seconds.
        check(port, "GET", "me", 401, first)                                                       # Reject expired credentials without logout.
        print("PASS  Expiry changes 200 to 401")                                                   # Verify the actual clock check.
        return                                                                                     # No other cases need short lifetimes.

    check(port, "POST", "login", 401, data={"username": "student1", "password": "wrong"})          # No token for a bad login.
    check(port, "GET", "me", 401)                                                                  # Missing token.
    check(port, "GET", "me", 401, "invalid")                                                       # Invalid token format.
    check(port, "POST", "logout", 401)                                                             # Logout also requires a token.
    print("PASS  Invalid credentials, missing and invalid tokens")                                 # Workshop rejection cases.
    profile = check(port, "GET", "me", 200, first)                                                 # Decode the protected response.
    if profile["profileId"] != 1 or profile["role"] != "USER":                                     # Owner and role come from the server.
        raise AssertionError("Wrong student identity")                                             # Fail if identity mapping changed.
    check(port, "GET", "admin", 403, first)                                                        # Permission denied to a valid student.
    check(port, "GET", "me", 200, first)                                                           # A 403 does not destroy a valid session.
    admin = login("admin")                                                                         # Independent role check.
    check(port, "GET", "admin", 200, admin)                                                        # Authorised for the same endpoint.
    print("PASS  Student 403, student still signed in, admin 200")                                 # Distinguish authentication from authorisation.

    other = login("student2")                                                                      # The next account gets a different owner.
    if check(port, "GET", "me", 200, other)["profileId"] != 2:                                     # Avoid mixing user identities.
        raise AssertionError("Wrong second account")                                               # Protect account isolation.
    second = login("student1")                                                                     # Simulate the first user on another device.
    check(port, "POST", "logout", 204, first)                                                      # Revoke only the first login.
    check(port, "GET", "me", 401, first)                                                           # The old JWT is unusable even before it expires.
    for token in [other, second, admin]:                                                           # Check the other sessions before logging them out.
        check(port, "GET", "me", 200, token)                                                       # Still active.
        check(port, "POST", "logout", 204, token)                                                  # End the remaining session.
    print("PASS  Revocation, second device and second account")                                    # All checks completed.


def run_host(expiry):                                                                              # Start a new process with an OS-assigned port.
    env = os.environ.copy()                                                                        # Do not change the developer's shell.
    env["JWT_DEMO_PORT"] = "0"                                                                     # Avoid hitting another backend.
    env["JWT_DEMO_SECONDS"] = "3" if expiry else "1800"                                            # Switch lifetimes without editing the app.
    env["JWT_DEMO_MYSQL"] = ""                                                                     # Use an isolated memory store for repeatable tests.
    env["Logging__LogLevel__Default"] = "Warning"                                                  # Keep request logs out of the startup pipe.
    env["Logging__LogLevel__Microsoft.Hosting.Lifetime"] = "Information"                           # Read the server's startup message.
    command = ["dotnet", "bin/Release/net10.0/JwtDemo.dll"]                                        # Avoid the interactive demo's Debug files.
    host = subprocess.Popen(command, cwd=demo, env=env, stdout=subprocess.PIPE, text=True)         # Capture the demo passwords privately.
    try:                                                                                           # Clean up even if any check fails.
        passwords = {}                                                                             # Ephemeral demo credentials.
        for line in host.stdout:                                                                   # Wait for startup.
            account = re.fullmatch(r"\s*(student1|student2|admin)\s+(\d{8})\s*", line)             # One account per line.
            if account:                                                                            # Ignore other diagnostic output.
                passwords[account[1]] = account[2]                                                 # Never write passwords to disk.
            address = re.search(r"Now listening on: http://127\.0\.0\.1:(\d+)", line)              # Wait for the bound port.
            if address:                                                                            # Test only this child.
                run_tests(int(address[1]), passwords, expiry)                                      # Fail fast on an unexpected status.
                return                                                                             # All cases for this run passed.
        raise RuntimeError("JwtDemo did not start")                                                # Review the build and startup error.
    finally:                                                                                       # Stop only the process started above.
        host.terminate()                                                                           # Close the temporary API.
        host.wait(timeout=10)                                                                      # Reap the child process.


if __name__ == "__main__":                                                                         # Run from the repository root.
    command = ["dotnet", "build", "JwtDemo.csproj", "--nologo", "-c", "Release"]                   # Run alongside the interactive demo.
    subprocess.run(command, cwd=demo, check=True)                                                  # Verify the current code.
    run_host(False)                                                                                # Standard workshop flow.
    run_host(True)                                                                                 # Real short-lived token.
