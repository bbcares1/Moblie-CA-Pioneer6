"""Authors: bbcares1 and Imran"""
from services.openrouter import complete


def read_reply(choice):
    reply = (choice.message.content or "").strip()
    if choice.finish_reason != "stop" or not reply or len(reply) > 4000:
        raise ValueError("Incomplete chat reply")
    if "<think>" in reply or "</think>" in reply:
        raise ValueError("Unexpected reasoning in reply")
    return reply


def generate_reply(messages: list[dict[str, str]], request_id: str) -> str:
    return complete(messages, read_reply, request_id=request_id)
