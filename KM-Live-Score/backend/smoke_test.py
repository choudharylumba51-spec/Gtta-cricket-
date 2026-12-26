import json
import urllib.error
import urllib.request

BASE = "https://km-cricket-sync.choudharylumba51.workers.dev"

def call(path, method="GET", body=None, headers=None):
    data = None if body is None else json.dumps(body).encode()
    request_headers = {"Content-Type": "application/json", "User-Agent": "KM-Cricket-Backend-Smoke-Test/1.0 (+https://github.com/choudharylumba51-spec/Gtta-cricket-)"}
    if headers:
        request_headers.update(headers)
    request = urllib.request.Request(BASE + path, data=data, headers=request_headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            return response.status, json.loads(response.read().decode())
    except urllib.error.HTTPError as error:
        return error.code, json.loads(error.read().decode())

status, health = call("/health")
assert status == 200 and health.get("ok") is True, (status, health)
initial = {"home":"KM XI","away":"TEST XI","runs":0,"wickets":0,"overs":"0.0"}
status, room = call("/api/rooms", "POST", {"state":initial})
assert status == 200 and len(room["code"]) == 6 and room.get("token"), (status, room)
code, token = room["code"], room["token"]
status, current = call("/api/rooms/" + code)
assert status == 200 and current["state"]["runs"] == 0, (status, current)
updated = {"home":"KM XI","away":"TEST XI","runs":4,"wickets":0,"overs":"0.1"}
status, result = call("/api/rooms/" + code, "PUT", {"state":updated}, {"X-Controller-Token":token})
assert status == 200 and result.get("ok") is True, (status, result)
status, current = call("/api/rooms/" + code)
assert status == 200 and current["state"]["runs"] == 4, (status, current)
status, denied = call("/api/rooms/" + code, "PUT", {"state":{"runs":99}}, {"X-Controller-Token":"wrong-token"})
assert status == 403, (status, denied)
print("PASS: health, room creation, display read, controller update, live state read, and token protection.")
