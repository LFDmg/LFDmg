"""WSGI entry point behind trusted authentication that sets REMOTE_USER to the verified Minecraft UUID."""
import json
import os
from pathlib import Path
from urllib.parse import urlsplit
from uuid import UUID
from http import HTTPStatus

from .hypixel import Hypixel, LookupError
from .service import ProfileService

PATH = "/profile/lookup"


def application(service, origin):
    def app(environ, start_response):
        headers = [("Content-Type", "application/json; charset=utf-8"),
                   ("Cache-Control", "no-store"), ("X-Content-Type-Options", "nosniff")]
        try:
            if environ.get("PATH_INFO") != PATH:
                raise LookupError(404, "not_found")
            if environ.get("REQUEST_METHOD") != "POST":
                headers.append(("Allow", "POST"))
                raise LookupError(405, "method_not_allowed")
            try:
                owner = UUID(environ.get("REMOTE_USER", "")).hex
            except (ValueError, TypeError, AttributeError):
                raise LookupError(401, "authentication_required") from None
            if environ.get("HTTP_ORIGIN") != origin:
                raise LookupError(403, "invalid_origin")
            if environ.get("CONTENT_TYPE", "").partition(";")[0].strip().lower() != "application/json":
                raise LookupError(415, "unsupported_content_type")
            try:
                length = int(environ.get("CONTENT_LENGTH", ""))
                if not 0 < length <= 256 or environ.get("QUERY_STRING"):
                    raise ValueError
                raw = environ["wsgi.input"].read(length)
                if len(raw) != length or json.loads(raw) != {"action": "lookup_profile"}:
                    raise ValueError
            except (ValueError, UnicodeError):
                raise LookupError(400, "invalid_lookup_request") from None
            result, status = service.lookup(owner), 200
        except LookupError as error:
            result, status = {"error": error.code}, error.status
            if error.retry:
                headers.append(("Retry-After", str(error.retry)))
        body = json.dumps(result, ensure_ascii=False).encode()
        headers.append(("Content-Length", str(len(body))))
        start_response(f"{status} {HTTPStatus(status).phrase}", headers)
        return [body]

    return app


def create_app():
    """Called by the production WSGI server. Importing this module performs no lookup."""
    origin = os.environ["LFD_PROFILE_ORIGIN"]
    parsed = urlsplit(origin)
    if parsed.scheme != "https" or not parsed.hostname or parsed.username is not None or origin != "https://" + parsed.netloc:
        raise ValueError("LFD_PROFILE_ORIGIN must be an HTTPS origin")
    db_path = Path(os.environ["LFD_PROFILE_DB"]).resolve()
    key = os.environ["HYPIXEL_API_KEY"].strip()
    if not key:
        raise ValueError("Missing backend credentials")
    if not db_path.parent.is_dir() or db_path.parent.stat().st_mode & 0o077:
        raise ValueError("Use a private external directory for LFD_PROFILE_DB")
    if db_path.is_relative_to(Path(__file__).resolve().parents[1]):
        raise ValueError("Keep LFD_PROFILE_DB outside the source tree")
    return application(ProfileService(db_path, Hypixel(key)), origin)
