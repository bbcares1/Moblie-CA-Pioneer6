"""Authors: bbcares1 and Imran. Run with two seeded accounts in a disposable MySQL database."""
import json
import os
import re
import subprocess
from collections import deque
from contextlib import ExitStack
from datetime import datetime, timedelta, timezone
from http.client import HTTPConnection
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from threading import Thread

backend = Path(__file__).resolve().parents[1] / "backend/AndroidBackend/AndroidBackend"


class LocalAI(BaseHTTPRequestHandler):
    """Capture the actual model input so assertions do not depend on generated text."""
    def do_POST(self):
        if self.headers.get("Transfer-Encoding") == "chunked":
            body = bytearray()
            while size := int(self.rfile.readline(), 16):
                body.extend(self.rfile.read(size))
                self.rfile.readline()
            self.rfile.readline()
        else:
            body = self.rfile.read(int(self.headers["Content-Length"]))
        payload = json.loads(body)
        self.server.prompt = payload["system"]
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps({"requestId": payload["requestId"], "reply": "ok"}).encode())

    def log_message(self, *args):
        pass


def verify(port, ai, cleanup):
    def call(method, path, status, token=None, body=None):
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = "Bearer " + token
        client = HTTPConnection("127.0.0.1", port, timeout=15)
        try:
            client.request(method, "/api/" + path, json.dumps(body) if body else None, headers)
            response = client.getresponse()
            raw = response.read()
            assert response.status == status, (method, path, status, response.status)
            return json.loads(raw) if raw else None
        finally:
            client.close()

    def login(i):
        token = call("POST", "account/login", 200, body={
            "accountNumber": f"STUDENT{i}", "password": os.environ[f"SLEEP_TEST_PASSWORD_{i}"]
        })["token"]
        cleanup.callback(call, "POST", "auth/logout", 204, token)
        return token

    first, second = login(1), login(2)
    now = datetime.now(timezone.utc)
    # Select an offset on the other side of midnight from UTC.
    offset = -840 if now.hour < 12 else 840
    today = (now + timedelta(minutes=offset)).date()
    route = f"dashboard/today?offsetMinutes={offset}"
    call("GET", route, 401)
    call("GET", "dashboard/today?offsetMinutes=841", 400, first)
    call("GET", "dashboard/today", 400, first)
    call("GET", "agent/recommendations", 401)
    call("POST", "chat", 401, body={"message": "Hello"})

    for resource, fields, invalid in [
        ("exercise", {"activity": "Walk", "exerciseMinutes": 24}, {"exerciseMinutes": 1441}),
        ("meals", {"name": "Soup", "calories": 75}, {"calories": -1}),
    ]:
        entry = dict(fields, date=today.isoformat())
        call("POST", resource, 400, first, entry | invalid)
        row = call("POST", resource, 201, first, entry)
        path = f"{resource}/{row['id']}"
        call("GET", path, 404, second)
        call("PUT", path, 404, second, entry)
        call("DELETE", path, 404, second)
        call("PUT", path, 400, first, entry | invalid)
        call("GET", path, 200, first)
        call("DELETE", path, 204, first)
        call("GET", path, 404, first)
        call("DELETE", path, 404, first)
    print("PASS Exercise and meals: invalid values, ownership and deletion")

    def create(resource, token=first, days=0, *, scope=cleanup, **fields):
        fields["date"] = (today - timedelta(days=days)).isoformat()
        row = call("POST", resource, 201, token, fields)
        path = f"{resource}/{row['id']}"
        scope.callback(call, "DELETE", path, 204, token)
        return path

    def check_chat(expected):
        ai.prompt = None
        call("POST", "chat", 200, first, {
            "message": "Show my week", "offsetMinutes": offset,
            "goals": {"sleepHours": 8, "exerciseMinutes": 30, "calories": 2000}
        })
        assert json.loads(ai.prompt.rsplit("Daily logs: ", 1)[1]) == expected
        assert "private" not in ai.prompt

    empty = dict(date=today.isoformat(), sleepHours=None, exerciseMinutes=None, calories=None)
    assert call("GET", route, 200, first) == empty
    check_chat([])
    create("sleep", days=6, sleepHours=0)
    create("sleep", days=7, sleepHours=13)
    create("exercise", days=-1, activity="Future", exerciseMinutes=88)
    create("sleep", second, sleepHours=11)
    create("exercise", second, activity="Other", exerciseMinutes=42)
    create("meals", second, name="Other", calories=1000)
    oldest = dict(empty, date=(today - timedelta(days=6)).isoformat(), sleepHours=0)
    with ExitStack() as entries:
        create("sleep", scope=entries, sleepHours=6)
        nap = create("sleep", scope=entries, sleepHours=1)
        call("PUT", nap, 200, first, {"date": today.isoformat(), "sleepHours": 1.5})
        create("exercise", scope=entries, activity="Walk", exerciseMinutes=15, notes="private")
        create("exercise", scope=entries, activity="Run", exerciseMinutes=10)
        create("meals", scope=entries, name="private", calories=400)
        create("meals", scope=entries, name="Soup", calories=75)
        actual = call("GET", route, 200, first)
        assert actual == dict(empty, sleepHours=7.5, exerciseMinutes=25, calories=475)
        check_chat([oldest, actual])
        assert "2 days logged, average 3.75" in ai.prompt
    assert call("GET", route, 200, first) == empty
    check_chat([oldest])
    print("PASS Dashboard and chat: totals, updates, deletion, ownership, timezone, seven days and zero")


if __name__ == "__main__":
    if not os.environ.get("JWT_DEMO_MYSQL"):
        raise SystemExit("Set JWT_DEMO_MYSQL for a disposable, seeded test database.")
    with HTTPServer(("127.0.0.1", 0), LocalAI) as ai, ExitStack() as stack:
        Thread(target=ai.serve_forever, daemon=True).start()
        stack.callback(ai.shutdown)
        env = dict(os.environ, DOTNET_ENVIRONMENT="Development", ASPNETCORE_ENVIRONMENT="Development",
                   JWT_DEMO_PORT="0", AI__FastApiUrl=f"http://127.0.0.1:{ai.server_port}/")
        host = subprocess.Popen(["dotnet", "bin/Debug/net10.0/AndroidBackend.dll"], cwd=backend,
                                env=env, stdout=subprocess.PIPE, text=True)
        stack.callback(host.wait, timeout=10)
        stack.callback(host.terminate)
        for line in host.stdout:
            match = re.search(r"Now listening on: http://127\.0\.0\.1:(\d+)", line)
            if match:
                Thread(target=deque, args=(host.stdout, 0), daemon=True).start()
                verify(int(match[1]), ai, stack)
                break
        else:
            raise RuntimeError("API did not start")
