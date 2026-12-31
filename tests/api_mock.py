"""Official-schema-inspired fixtures. All requests use injected transports."""
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from email.utils import format_datetime
from io import BytesIO
from pathlib import Path
from tempfile import TemporaryDirectory
from threading import Event
import json
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from backend.app import application
from backend.hypixel import Hypixel, LookupError, PROFILE, quota_delay
from backend.service import CACHE_SECONDS, ProfileService

OWNER = "00000000000040008000000000000001"
OTHER = "00000000000040008000000000000002"
ORIGIN = "https://lfdmg.example.test"


def call(app, **changes):
    body = b'{"action":"lookup_profile"}'
    environ = {"PATH_INFO": "/profile/lookup", "REQUEST_METHOD": "POST", "REMOTE_USER": OWNER,
               "HTTP_ORIGIN": ORIGIN, "CONTENT_LENGTH": str(len(body)),
               "CONTENT_TYPE": "application/json", "wsgi.input": BytesIO(body)}
    environ.update(changes)
    result = []
    data = json.loads(b"".join(app(environ, lambda status, headers: result.extend([status, dict(headers)]))))
    return int(result[0].split()[0]), result[1], data


def check_api():
    calls = []
    class Connection:
        def __init__(self, host, timeout):
            assert host == "api.hypixel.net" and timeout == 8
        def request(self, method, path, headers):
            calls.append((method, path, headers))
        def getresponse(self):
            return self
        status = 200
        def getheaders(self):
            return []
        def read(self, limit):
            return b'{"success":true,"profiles":null}'
        def close(self):
            pass

    transport = Hypixel("mock-only-value", Connection)
    transport.profiles(OWNER)
    transport.public("/v2/skyblock/bazaar")
    assert calls[0] == ("GET", PROFILE + "?uuid=" + OWNER,
                        {"Accept": "application/json", "API-Key": "mock-only-value"})
    assert calls[1][2] == {"Accept": "application/json"}
    try:
        transport.public(PROFILE)
    except ValueError:
        pass
    else:
        raise AssertionError("Protected endpoint allowed through public transport")
    def timeout(*args, **kwargs):
        raise TimeoutError("mock internal message")
    try:
        Hypixel("mock-only-value", timeout).profiles(OWNER)
    except LookupError as error:
        assert (error.status, error.code, error.retry) == (503, "upstream_unavailable", 30)
    else:
        raise AssertionError("Timeout was not handled")
    Connection.status = 302
    assert transport.profiles(OWNER)[0] == 302 and len(calls) == 3
    assert quota_delay(429, {"retry-after": format_datetime(datetime.fromtimestamp(190, timezone.utc))}, 100) == 91
    assert quota_delay(429, {"ratelimit-reset": "bad"}, 100) == 60

    class MockApi:
        count = 0
        block = False
        status, headers = 200, {}
        payload = {"success": True, "profiles": [
            {"cute_name": "Mock", "selected": True, "members": {OWNER: {"inventory": "discarded"}}},
            {"cute_name": "Other", "members": {OTHER: {}}}]}
        entered, release = Event(), Event()
        def profiles(self, owner):
            self.count += 1
            if self.block:
                self.entered.set()
                assert self.release.wait(5)
            return self.status, self.headers, self.payload

    with TemporaryDirectory() as folder:
        db = Path(folder) / "profiles.sqlite"
        now = [1000]
        api = MockApi()
        app = application(ProfileService(db, api, lambda: now[0]), ORIGIN)
        assert call(app, REQUEST_METHOD="GET")[0] == 405
        assert call(app, REMOTE_USER="", HTTP_REMOTE_USER=OWNER)[0] == 401
        assert call(app, HTTP_ORIGIN="https://other.test")[0] == 403
        assert call(app, QUERY_STRING="uuid=" + OTHER)[0] == 400
        assert call(app, CONTENT_TYPE="text/plain")[0] == 415
        assert call(app, CONTENT_LENGTH="1000")[0] == 400
        assert api.count == 0

        api.block = True
        with ThreadPoolExecutor(2) as workers:
            first = workers.submit(call, app)
            assert api.entered.wait(3)
            second = workers.submit(call, app)
            api.release.set()
            replies = [first.result(), second.result()]
        assert api.count == 1
        assert [r[2]["cached"] for r in replies] == [False, True]
        assert replies[0][2]["profiles"] == [{"name": "Mock", "selected": True}]
        assert replies[0][1]["Cache-Control"] == "no-store"
        assert b"discarded" not in db.read_bytes()
        api.block = False

        # A new server instance reuses the private disk cache.
        app = application(ProfileService(db, api, lambda: now[0]), ORIGIN)
        now[0] += CACHE_SECONDS - 1
        assert call(app)[2]["cached"] and api.count == 1
        now[0] += 1
        api.status, api.headers = 429, {"retry-after": "120"}
        assert call(app)[1]["Retry-After"] == "120"
        assert call(app, REMOTE_USER=OTHER)[2]["error"] == "lookup_cooldown" and api.count == 2
        now[0] += 120
        api.status, api.headers = 200, {"ratelimit-remaining": "0", "ratelimit-reset": "85"}
        assert call(app)[0] == 200
        assert call(app)[2]["cached"]
        assert call(app, REMOTE_USER=OTHER)[1]["Retry-After"] == "85"
        now[0] += 85
        api.status, api.headers = 403, {}
        assert call(app, REMOTE_USER=OTHER)[2] == {"error": "profile_service_unavailable"}
        assert call(app)[2]["cached"]
        now[0] += 300
        api.status, api.payload = 200, None
        status, headers, body = call(app, REMOTE_USER=OTHER)
        assert (status, headers["Retry-After"], body["error"]) == (502, "30", "invalid_upstream_response")
        now[0] += 30
        api.payload = {"success": True, "profiles": None}
        assert call(app, REMOTE_USER=OTHER)[2]["profiles"] == []
        assert call(app, REMOTE_USER=OTHER)[2]["cached"]
    print("Mock API transport, explicit action, shared cache, concurrency and backoff checks passed")
