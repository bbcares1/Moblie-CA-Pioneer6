import json
import unittest
from unittest.mock import patch

from fastapi import HTTPException
from pydantic import ValidationError

from routers.chat_router import ChatRequest, Turn, chat


class ChatTests(unittest.TestCase):
    def setUp(self):
        self.request = ChatRequest(
            requestId="test-1", system="Saved totals", message="And today?",
            history=[Turn(question="How was my sleep?", reply="Two days logged.")],
        )

    @patch("services.chatbot.HTTPConnection")
    def test_local_request_keeps_roles_and_returns_only_final_text(self, connect):
        connection = connect.return_value
        response = connection.getresponse.return_value
        response.status = 200
        response.read.return_value = json.dumps({
            "done": True, "message": {"content": '{"reply":"7 hours"}', "thinking": "ignored"}
        })
        answer = chat(self.request)
        self.assertEqual((answer.requestId, answer.reply), ("test-1", "7 hours"))
        connect.assert_called_once_with("127.0.0.1", 11434, timeout=75)
        payload = json.loads(connection.request.call_args.args[2])
        self.assertEqual(payload["model"], "qwen3:4b")
        self.assertEqual([m["role"] for m in payload["messages"][:4]],
                         ["system", "user", "assistant", "user"])
        self.assertEqual(payload["messages"][3]["content"], "And today?")

    @patch("services.chatbot.HTTPConnection")
    def test_model_errors_do_not_become_answers(self, connect):
        response = connect.return_value.getresponse.return_value
        for status, content in [(404, "{}"), (200, "bad json"), (200, '{"done":false}')]:
            response.status = status
            response.read.return_value = content
            with self.assertRaises(HTTPException) as failure:
                chat(self.request)
            self.assertEqual(failure.exception.status_code, 502)

    def test_blank_questions_and_oversized_history_are_rejected(self):
        for change in [{"message": "  "}, {"history": self.request.history * 6}]:
            with self.assertRaises(ValidationError):
                ChatRequest.model_validate(self.request.model_dump() | change)
