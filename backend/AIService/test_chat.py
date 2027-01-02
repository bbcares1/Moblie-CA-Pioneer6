"""Authors: bbcares1 and Imran"""
import os
import unittest
from types import SimpleNamespace
from unittest.mock import patch

from fastapi import HTTPException
from httpx2 import Request, Response
from openai import APITimeoutError, APIStatusError
from pydantic import ValidationError

from routers.chat_router import ChatRequest, Turn, chat
from services.openrouter import FREE, BACKUP


def reply(text, reason="stop"):
    message = SimpleNamespace(content=text, refusal=None)
    return SimpleNamespace(choices=[SimpleNamespace(message=message, finish_reason=reason)], usage=None)


@patch.dict(os.environ, OPENROUTER_API_KEY="test-only")
@patch("services.openrouter.OpenAI")
class ChatTests(unittest.TestCase):
    def setUp(self):
        self.request = ChatRequest(
            requestId="test-1", system="Saved totals", message="And today?",
            history=[Turn(question="How was my sleep?", reply="Two days logged.")],
        )

    def test_free_reply_keeps_roles_and_request_id(self, client):
        create = client.return_value.__enter__.return_value.chat.completions.create
        create.return_value = reply("7 hours")
        answer = chat(self.request)
        self.assertEqual((answer.requestId, answer.reply), ("test-1", "7 hours"))
        create.assert_called_once()
        payload = create.call_args.kwargs
        self.assertEqual(payload["model"], FREE)
        self.assertEqual([m["role"] for m in payload["messages"]],
                         ["system", "user", "assistant", "user"])
        self.assertEqual(payload["messages"][-1]["content"], "And today?")
        self.assertEqual(payload["messages"][0]["content"], "Saved totals")

    def test_retryable_failures_get_one_backup_attempt(self, client):
        create = client.return_value.__enter__.return_value.chat.completions.create
        req = Request("POST", "https://example.test")
        failures = [APITimeoutError(request=req), reply(" "), reply("partial", "length")]
        for status in (429, 503):
            failures.append(APIStatusError("Unavailable", response=Response(status, request=req), body=None))
        for failure in failures:
            create.reset_mock()
            create.side_effect = [failure, reply("7 hours")]
            self.assertEqual(chat(self.request).reply, "7 hours")
            self.assertEqual([c.kwargs["model"] for c in create.call_args_list], [FREE, BACKUP])
            self.assertEqual(create.call_args.kwargs["messages"], create.call_args_list[0].kwargs["messages"])

    def test_invalid_answers_and_refusals_are_not_displayed(self, client):
        create = client.return_value.__enter__.return_value.chat.completions.create
        for responses in [[reply("bad", "content_filter")], [reply(None), reply("<think>hidden")]]:
            create.reset_mock()
            create.side_effect = responses
            with self.assertRaises(HTTPException) as failure:
                chat(self.request)
            self.assertEqual(failure.exception.status_code, 502)
            self.assertEqual(create.call_count, len(responses))

    def test_blank_questions_and_oversized_history_are_rejected(self, client):
        for change in [{"message": "  "}, {"history": self.request.history * 6}]:
            with self.assertRaises(ValidationError):
                ChatRequest.model_validate(self.request.model_dump() | change)
        client.assert_not_called()
