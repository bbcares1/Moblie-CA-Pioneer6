"""Ryan and Imran | Run against a private instance of AndroidBackend using Python 3.10+ and .NET 10."""
import json
import os
import re
import subprocess
import time
from http.client import HTTPConnection
from pathlib import Path

demo = Path(__file__).resolve().parents[1] / "backend/AndroidBackend/AndroidBackend"

def check(port, method, path, expected, token=None, data=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    body = json.dumps(data) if data else None
    connection = HTTPConnection("127.0.0.1", port, timeout=10)
    try:
        url = path if path.startswith("/") else "/api/auth/" + path
        connection.request(method, url, body, headers)
        response = connection.getresponse()
        raw = response.read()
        if response.status != expected:
            raise AssertionError(f"{method} {path}: expected {expected}, got {response.status}")
        return json.loads(raw) if raw and expected == 200 else None
    finally:
        connection.close()

def run_tests(port, passwords, expiry):
    def login(name):
        data = {"username": name, "password": passwords[name]}
        return check(port, "POST", "login", 200, data=data)["token"]

    profile_update = {"displayName": "Test"}
    first = login("student1")
    if expiry:
        check(port, "GET", "me", 200, first)
        time.sleep(4)
        check(port, "GET", "me", 401, first)
        check(port, "GET", "/api/profile/me", 401, first)
        check(port, "PUT", "/api/profile/me", 401, first, profile_update)
        print("PASS  Expiry changes 200 to 401")
        return

    check(port, "POST", "login", 401, data={"username": "student1", "password": "wrong"})
    check(port, "GET", "me", 401)
    check(port, "GET", "me", 401, "invalid")
    check(port, "POST", "logout", 401)
    print("PASS  Invalid credentials, missing and invalid tokens")

    check(port, "GET", "/api/profile/me", 401)
    check(port, "PUT", "/api/profile/me", 401, data=profile_update)
    chat = {"message": "How was my sleep?", "offsetMinutes": 480,
            "goals": {"sleepHours": 8, "exerciseMinutes": 30, "calories": 2000}}
    check(port, "POST", "/api/chat", 401, data=chat)
    check(port, "GET", "/api/meals/1/photo", 401)
    print("PASS  Profile, chat and meal photos require a token")

    profile = check(port, "GET", "me", 200, first)
    if profile["profileId"] != 1 or profile["role"] != "USER":
        raise AssertionError("Wrong student identity")
    check(port, "GET", "admin", 403, first)
    check(port, "GET", "me", 200, first)
    admin = login("admin")
    check(port, "GET", "admin", 200, admin)
    print("PASS  Student 403, student still signed in, admin 200")

    account = check(port, "POST", "/api/account/login", 200,
                    data={"accountNumber": "student1", "password": passwords["student1"]})
    if not account["success"] or account["userId"] != 1:
        raise AssertionError("Account login contract changed")
    for route in ("/api/records/sleep", "/api/records/exercise", "/api/meals",
                  "/api/dashboard/today?offsetMinutes=480", "/api/agent/recommendations"):
        check(port, "GET", route, 401)
        check(port, "GET", route, 503, account["token"])
    # Reject unauthorised actions before accessing a database or calling a model.
    review = {"sleepHours": 8, "exerciseMinutes": 30, "offsetMinutes": 480}
    check(port, "POST", "/api/agent/review", 401, data=review)
    check(port, "POST", "/api/agent/review", 503, first, review)
    check(port, "POST", "/api/agent/review", 400, first, dict(review, userId=2))
    check(port, "POST", "/api/agent/proposals/unknown", 401, data={"approved": True})
    check(port, "POST", "/api/agent/proposals/unknown", 404, first, {"approved": True})
    check(port, "POST", "logout", 204, account["token"])
    print("PASS  Android login route and explicit no-database responses")

    other = login("student2")
    if check(port, "GET", "me", 200, other)["profileId"] != 2:
        raise AssertionError("Wrong second account")
    second = login("student1")
    check(port, "POST", "logout", 204, first)
    check(port, "GET", "me", 401, first)
    check(port, "GET", "/api/profile/me", 401, first)
    check(port, "PUT", "/api/profile/me", 401, first, profile_update)
    for token in [other, second, admin]:
        check(port, "GET", "me", 200, token)
        check(port, "POST", "logout", 204, token)
    print("PASS  Revocation, second device and second account")

def run_host(expiry):
    env = os.environ.copy()
    env["DOTNET_ENVIRONMENT"] = env["ASPNETCORE_ENVIRONMENT"] = "Development"
    env["JWT_DEMO_PORT"] = "0"
    env["JWT_DEMO_SECONDS"] = "3" if expiry else "1800"
    env["JWT_DEMO_MYSQL"] = ""
    env["Logging__LogLevel__Default"] = "Warning"
    env["Logging__LogLevel__Microsoft.Hosting.Lifetime"] = "Information"
    command = ["dotnet", "bin/Release/net10.0/AndroidBackend.dll"]
    host = subprocess.Popen(command, cwd=demo, env=env, stdout=subprocess.PIPE, text=True)
    try:
        passwords = {}
        for line in host.stdout:
            account = re.fullmatch(r"\s*(student1|student2|admin)\s+(\d{8})\s*", line)
            if account:
                passwords[account[1]] = account[2]
            address = re.search(r"Now listening on: http://127\.0\.0\.1:(\d+)", line)
            if address:
                run_tests(int(address[1]), passwords, expiry)
                return
        raise RuntimeError("AndroidBackend did not start")
    finally:
        host.terminate()
        host.wait(timeout=10)

if __name__ == "__main__":
    command = ["dotnet", "build", "AndroidBackend.csproj", "--nologo", "-c", "Release"]
    subprocess.run(command, cwd=demo, check=True)
    run_host(False)
    run_host(True)
