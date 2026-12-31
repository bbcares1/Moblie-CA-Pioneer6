"""Jia | Run only on a local test server with two seeded student accounts."""
import json
import os
from http.client import HTTPConnection


def run(port, first_password, second_password):
    def call(method, path, expected, token=None, data=None):
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = "Bearer " + token
        client = HTTPConnection("127.0.0.1", port, timeout=10)
        try:
            client.request(method, "/api/" + path, json.dumps(data) if data else None, headers)
            response = client.getresponse()
            raw = response.read()
            if response.status != expected:
                raise AssertionError(f"{method} {path}: expected {expected}, got {response.status}")
            return json.loads(raw) if raw else None
        finally:
            client.close()

    def login(name, password):
        return call("POST", "auth/login", 200, data={
            "accountNumber": name, "password": password
        })["token"]

    call("GET", "sleep", 401)
    first = login("STUDENT1", first_password)
    second = login("STUDENT2", second_password)
    entry = {"date": "2026-12-24", "sleepHours": 7.5}
    for invalid in [{"date": entry["date"]}, {"sleepHours": 8}, dict(entry, date="invalid"),
                    dict(entry, sleepHours=25), dict(entry, sleepHours=-1)]:
        call("POST", "sleep", 400, first, invalid)

    created = call("POST", "sleep", 201, first, entry)
    item = "sleep/" + str(created["id"])
    assert call("GET", item, 200, first)["sleepHours"] == 7.5
    assert created in call("GET", "sleep", 200, first)
    assert created not in call("GET", "sleep", 200, second)
    call("GET", item, 404, second)
    call("PUT", item, 404, second, entry)
    call("DELETE", item, 404, second)
    call("PUT", item, 400, first, dict(entry, sleepHours=25))
    # Optional notes, including clients which only send the date and hours.
    long_note = "x" * 501
    call("POST", "sleep", 400, first, dict(entry, notes=long_note))
    call("PUT", item, 400, first, dict(entry, notes=long_note))
    note = "Quiet night 睡得好"
    noted = call("POST", "sleep", 201, first, dict(entry, notes="  " + note + "  "))
    note_path = "sleep/" + str(noted["id"])
    assert noted["notes"] == note
    assert noted in call("GET", "sleep", 200, first)
    assert noted not in call("GET", "sleep", 200, second)
    call("PUT", note_path, 404, second, dict(entry, notes="changed"))
    assert call("PUT", note_path, 200, first, entry)["notes"] == note
    call("PUT", note_path, 200, first, dict(entry, notes="x" * 500))
    assert call("GET", note_path, 200, first)["notes"] == "x" * 500
    call("PUT", note_path, 200, first, dict(entry, notes=""))
    assert call("GET", note_path, 200, first).get("notes") is None
    call("DELETE", note_path, 204, first)
    print("PASS Sleep notes: create, edit, preserve, clear, length, ownership")
    for hours in (0, 24, 8):
        changed = dict(entry, date="2026-12-23", sleepHours=hours)
        call("PUT", item, 200, first, changed)
        saved = call("GET", item, 200, first)
        assert saved["sleepHours"] == hours and saved["date"] == changed["date"]
    call("DELETE", item, 204, first)
    call("GET", item, 404, first)
    call("PUT", item, 404, first, entry)
    call("DELETE", item, 404, first)
    assert all(row["id"] != created["id"] for row in call("GET", "sleep", 200, first))
    print("PASS Sleep API: CRUD, validation, ownership, deletion")


if __name__ == "__main__":
    run(int(os.environ["JWT_DEMO_PORT"]), os.environ["SLEEP_TEST_PASSWORD_1"],
        os.environ["SLEEP_TEST_PASSWORD_2"])
