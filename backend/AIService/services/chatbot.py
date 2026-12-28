import json
import logging
from http.client import HTTPConnection, HTTPException

log = logging.getLogger("uvicorn.error")


def generate_reply(messages: list[dict[str, str]], request_id: str) -> str:
    # Local Ollama only. Never forward credentials or fall back to a cloud model.
    payload = {
        "model": "qwen3:4b",
        # The installed Qwen template otherwise opens a reasoning block even with think=false.
        "messages": [*messages, {"role": "assistant", "content": "<think>\n\n</think>\n\n"}],
        "stream": False,
        "think": False,
        "format": {
            "type": "object",
            "properties": {"reply": {"type": "string"}},
            "required": ["reply"],
            "additionalProperties": False,
        },
        "options": {"temperature": 0.2, "num_ctx": 16384, "num_predict": 500},
    }
    connection = HTTPConnection("127.0.0.1", 11434, timeout=75)
    try:
        connection.request("POST", "/api/chat", json.dumps(payload).encode(),
                           {"Content-Type": "application/json"})
        response = connection.getresponse()
        log.info("Chat %s Ollama status %d", request_id, response.status)
        if response.status != 200:
            raise ValueError("Model error")
        result = json.loads(response.read())
        if not result.get("done") or result.get("done_reason") == "length":
            raise ValueError("Incomplete reply")
        reply = json.loads(result["message"]["content"])["reply"].strip()
        if not reply or len(reply) > 4000 or "<think>" in reply or "</think>" in reply:
            raise ValueError("Invalid reply")
        return reply
    except (HTTPException, KeyError, AttributeError, TypeError) as error:
        raise ValueError("Invalid model response") from error
    finally:
        connection.close()
