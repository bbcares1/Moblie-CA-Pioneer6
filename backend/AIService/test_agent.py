"""Author: Imran. Check setup failures without sending requests to OpenRouter."""
import os
import unittest
from types import SimpleNamespace
from unittest.mock import patch

from fastapi import HTTPException
from httpx2 import Request, Response
from openai import APIStatusError

from routers.agent_router import next_step
from services.openrouter import FREE, BACKUP


# Author: Imran
class AgentSetupTests(unittest.TestCase):
    @patch.dict(os.environ, OPENROUTER_API_KEY="")
    @patch("services.openrouter.OpenAI")
    def test_blank_key_stops_before_client_creation(self, client):
        with self.assertRaises(HTTPException) as error:
            next_step([])
        self.assertEqual(error.exception.status_code, 424)
        client.assert_not_called()

    @patch.dict(os.environ, OPENROUTER_API_KEY="test-only")
    @patch("services.openrouter.OpenAI")
    def test_provider_errors_do_not_end_the_android_session(self, client):
        create = client.return_value.__enter__.return_value.chat.completions.create
        for upstream, expected in [(401, 424), (402, 424), (403, 424), (429, 429), (504, 504)]:
            with self.subTest(upstream=upstream):
                create.reset_mock()
                response = Response(upstream, request=Request("POST", "https://example.test"))
                create.side_effect = APIStatusError("provider detail", response=response, body=None)
                with self.assertRaises(HTTPException) as error:
                    next_step([])
                self.assertEqual(error.exception.status_code, expected)
                self.assertNotIn("provider detail", error.exception.detail)
                self.assertEqual(create.call_count, 1 if expected == 424 else 2)

    @patch.dict(os.environ, OPENROUTER_API_KEY="test-only")
    @patch("services.openrouter.OpenAI")
    def test_invalid_tool_arguments_retry_only_the_current_turn(self, client):
        def result(name, args):
            fn = SimpleNamespace(name=name, arguments=args)
            message = SimpleNamespace(refusal=None, tool_calls=[SimpleNamespace(id="t1", function=fn)])
            choice = SimpleNamespace(finish_reason="tool_calls", message=message)
            return SimpleNamespace(choices=[choice], usage=None)

        create = client.return_value.__enter__.return_value.chat.completions.create
        create.side_effect = [
            result("get_sleep_records", '{"days": 30}'), result("get_goals", "{}")
        ]
        self.assertEqual([call.name for call in next_step([])], ["get_goals"])
        first, second = create.call_args_list
        self.assertEqual([first.kwargs["model"], second.kwargs["model"]], [FREE, BACKUP])
        self.assertEqual(first.kwargs["tools"], second.kwargs["tools"])
        self.assertEqual(first.kwargs["messages"], second.kwargs["messages"])
