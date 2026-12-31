"""Single deployment with a shared SQLite cache and serialized quota decisions."""
from contextlib import closing
import json
import math
import sqlite3
import time

from .hypixel import LookupError, quota_delay

CACHE_SECONDS = 4 * 3600


def summarize(payload, owner):
    if not isinstance(payload, dict) or payload.get("success") is not True or "profiles" not in payload:
        raise LookupError(502, "invalid_upstream_response")
    profiles = payload["profiles"]
    if profiles is None:
        return []
    if not isinstance(profiles, list):
        raise LookupError(502, "invalid_upstream_response")
    result = []
    for profile in profiles:
        if not isinstance(profile, dict) or not isinstance(profile.get("members"), dict):
            raise LookupError(502, "invalid_upstream_response")
        member = profile["members"].get(owner)
        if not isinstance(member, dict):
            continue
        name = profile.get("cute_name")
        if not isinstance(name, str) or not name or len(name) > 64:
            raise LookupError(502, "invalid_upstream_response")
        result.append({"name": name, "selected": profile.get("selected") is True})
    return result


class ProfileService:
    def __init__(self, db, api, clock=time.time):
        self.db, self.api, self.clock = db, api, clock
        with closing(sqlite3.connect(db)) as connection, connection:
            connection.execute("CREATE TABLE IF NOT EXISTS profile_cache "
                               "(owner TEXT PRIMARY KEY, fetched INTEGER NOT NULL, data TEXT NOT NULL)")
            connection.execute("CREATE TABLE IF NOT EXISTS throttle "
                               "(id INTEGER PRIMARY KEY CHECK (id=1), until INTEGER NOT NULL)")

    def lookup(self, owner):
        try:
            with closing(sqlite3.connect(self.db, timeout=2)) as connection, connection:
                connection.execute("BEGIN IMMEDIATE")
                now = self.clock()
                cached = connection.execute("SELECT fetched, data FROM profile_cache WHERE owner=?", (owner,)).fetchone()
                if cached and now < cached[0] + CACHE_SECONDS:
                    return self._result(cached[0], json.loads(cached[1]), True)
                connection.execute("DELETE FROM profile_cache WHERE fetched <= ?", (now - CACHE_SECONDS,))
                throttle = connection.execute("SELECT until FROM throttle WHERE id=1").fetchone()
                if throttle and throttle[0] > now:
                    raise LookupError(429, "lookup_cooldown", math.ceil(throttle[0] - now))
                # Persist backoff even when an upstream request fails.
                try:
                    result = self._fetch(connection, owner)
                except LookupError:
                    connection.commit()
                    raise
                return result
        except sqlite3.Error:
            raise LookupError(503, "cache_unavailable", 3) from None

    def _fetch(self, connection, owner):
        try:
            status, headers, payload = self.api.profiles(owner)
        except LookupError as error:
            self._hold(connection, error.retry)
            raise
        delay = quota_delay(status, headers, self.clock())
        self._hold(connection, delay)
        if status == 429:
            raise LookupError(429, "upstream_rate_limited", delay)
        if status in (401, 403):
            self._hold(connection, max(delay, 300))
            raise LookupError(503, "profile_service_unavailable", max(delay, 300))
        if status != 200:
            self._hold(connection, max(delay, 30))
            raise LookupError(503, "upstream_unavailable", max(delay, 30))
        try:
            profiles = summarize(payload, owner)
        except LookupError as error:
            retry = max(delay, 30)
            self._hold(connection, retry)
            raise LookupError(error.status, error.code, retry) from None
        fetched = math.ceil(self.clock())
        connection.execute("INSERT OR REPLACE INTO profile_cache VALUES (?, ?, ?)",
                           (owner, fetched, json.dumps(profiles, ensure_ascii=False)))
        return self._result(fetched, profiles, False)

    def _hold(self, connection, seconds):
        if seconds:
            connection.execute("INSERT OR REPLACE INTO throttle VALUES (1, ?)",
                               (math.ceil(self.clock() + seconds),))

    @staticmethod
    def _result(fetched, profiles, cached):
        return {"profiles": profiles, "fetched_at": fetched,
                "expires_at": fetched + CACHE_SECONDS, "cached": cached}
