import json
import threading
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse

EVENTS = []
LOCK = threading.Lock()


def parse_time(value):
    try:
        return datetime.strptime(value, "%Y-%m-%d %H:%M")
    except (TypeError, ValueError):
        return None


class CalendarHandler(BaseHTTPRequestHandler):
    def _json(self, status, payload):
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        path = urlparse(self.path).path
        if path == "/api/calendar/health":
            self._json(200, {"status": "UP", "count": len(EVENTS)})
            return
        if path == "/api/calendar/events":
            with LOCK:
                items = list(EVENTS)
            self._json(200, {"events": items})
            return
        self._json(404, {"message": "Not Found"})

    def do_POST(self):
        if urlparse(self.path).path != "/api/calendar/events":
            self._json(404, {"message": "Not Found"})
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            payload = json.loads(self.rfile.read(length).decode("utf-8"))
        except Exception:
            self._json(400, {"message": "请求体不是合法 JSON"})
            return

        expert = str(payload.get("expertName") or "").strip()
        time_text = str(payload.get("appointmentTime") or "").strip()
        when = parse_time(time_text)
        if not expert or when is None:
            self._json(400, {"message": "expertName 与 appointmentTime 必填，时间格式 yyyy-MM-dd HH:mm"})
            return

        with LOCK:
            for event in EVENTS:
                if event.get("expertName") != expert:
                    continue
                other = parse_time(event.get("appointmentTime"))
                if other and abs((other - when).total_seconds()) < 30 * 60:
                    self._json(409, {"message": "该专家在所选时间已有预约"})
                    return
            event_id = "CAL-%04d" % (len(EVENTS) + 1)
            trace_id = "CAL-%s-%s" % (when.strftime("%Y%m%d%H%M"), event_id)
            record = dict(payload)
            record["eventId"] = event_id
            record["traceId"] = trace_id
            EVENTS.append(record)

        self._json(201, {
            "eventId": event_id,
            "traceId": trace_id,
            "calendarUrl": "http://localhost:8091/api/calendar/events/" + event_id
        })

    def log_message(self, fmt, *args):
        return


if __name__ == "__main__":
    print("calendar service listening on 0.0.0.0:8091", flush=True)
    ThreadingHTTPServer(("0.0.0.0", 8091), CalendarHandler).serve_forever()
