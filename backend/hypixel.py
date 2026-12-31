"""Server-side Hypixel transport. Keep this package outside the client build."""
from contextlib import closing
from datetime import timezone
from email.utils import parsedate_to_datetime
import http.client
import json
from urllib.parse import urlencode

PROFILE = "/v2/skyblock/profiles"
PUBLIC = frozenset({"/v2/skyblock/bazaar", "/v2/resources/skyblock/items"})
MAX_BODY = 16 * 1024 * 1024


class LookupError(Exception):
    def __init__(self, status, code, retry=0):
        super().__init__(code)
        self.status, self.code, self.retry = status, code, retry


def quota_delay(status, headers, now):
    def seconds(name):
        try:
            return max(0, int(headers.get(name, "")))
        except (TypeError, ValueError):
            return 0

    retry = seconds("retry-after")
    if not retry and headers.get("retry-after"):
        try:
            parsed = parsedate_to_datetime(headers["retry-after"])
            if parsed.tzinfo is None:
                parsed = parsed.replace(tzinfo=timezone.utc)
            retry = max(0, int(parsed.timestamp() - now) + 1)
        except (TypeError, ValueError, OverflowError):
            pass
    reset = seconds("ratelimit-reset")
    if status == 429:
        return max(60, reset, retry)
    if status == 503:
        return max(30, retry)
    if headers.get("ratelimit-remaining") == "0":
        return max(60, reset)
    return 0


class Hypixel:
    def __init__(self, key, connect=http.client.HTTPSConnection):
        self._key = key
        self._connect = connect

    def profiles(self, owner):
        if not self._key:
            raise LookupError(503, "profile_service_unavailable")
        return self._get(PROFILE + "?" + urlencode({"uuid": owner}), {"API-Key": self._key})

    def public(self, endpoint):
        if endpoint not in PUBLIC:
            raise ValueError("Unsupported public endpoint")
        return self._get(endpoint, {})

    def _get(self, path, headers):
        try:
            with closing(self._connect("api.hypixel.net", timeout=8)) as connection:
                connection.request("GET", path, headers={"Accept": "application/json", **headers})
                response = connection.getresponse()
                limit_headers = {key.lower(): value.strip() for key, value in response.getheaders()}
                if response.status != 200:
                    return response.status, limit_headers, None
                raw = response.read(MAX_BODY + 1)
                if len(raw) > MAX_BODY:
                    return 200, limit_headers, None
                try:
                    return 200, limit_headers, json.loads(raw)
                except (ValueError, UnicodeError, RecursionError):
                    return 200, limit_headers, None
        except (OSError, http.client.HTTPException):
            raise LookupError(503, "upstream_unavailable", 30) from None
