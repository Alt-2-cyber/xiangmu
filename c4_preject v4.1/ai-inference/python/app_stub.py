from flask import Flask, request, jsonify
import random
import time
import requests

app = Flask(__name__)

LABELS = [
    ("normal", 0.10),
    ("sql_injection", 0.93),
    ("xss", 0.88),
    ("path_traversal", 0.84),
    ("command_injection", 0.90),
]


def infer_text(text: str):
    t = (text or "").lower()
    if "select" in t or " or " in t or "union" in t:
        return "sql_injection", 0.95, "sql pattern detected"
    if "<script" in t or "onerror=" in t:
        return "xss", 0.91, "xss pattern detected"
    if "../" in t or "..\\" in t:
        return "path_traversal", 0.87, "path traversal pattern detected"
    if ";" in t and ("cmd" in t or "bash" in t or "powershell" in t):
        return "command_injection", 0.90, "command pattern detected"
    label, score = random.choice(LABELS)
    reason = "stub inference"
    return label, score, reason


@app.get("/health")
def health():
    return jsonify({"status": "UP"})


@app.post("/api/v1/inference/predict")
def predict():
    body = request.get_json(silent=True) or {}
    event_id = body.get("eventId") or f"evt-{int(time.time() * 1000)}"
    text = body.get("text") or body.get("payload") or ""
    source_ip = body.get("sourceIp") or "127.0.0.1"

    label, score, reason = infer_text(text)

    risk = "low"
    if score >= 0.9:
        risk = "high"
    elif score >= 0.7:
        risk = "medium"

    result = {
        "eventId": event_id,
        "attackType": label,
        "confidence": score,
        "sourceIp": source_ip,
        "riskLevel": risk,
        "reason": reason,
        "timestamp": int(time.time() * 1000)
    }

    alert_url = body.get("alertIngestUrl", "http://localhost:8084/api/v1/inference-results")
    try:
        requests.post(alert_url, json=result, timeout=2)
    except Exception:
        pass

    return jsonify({
        "code": 200,
        "message": "success",
        "data": result,
        "traceId": f"stub-{event_id}",
        "timestamp": int(time.time() * 1000)
    })


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=8086, debug=False)
