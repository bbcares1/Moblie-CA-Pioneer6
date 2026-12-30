"""Author: Imran. Check setup failures without sending requests to OpenRouter."""
import os
import unittest
from unittest.mock import patch

from fastapi import HTTPException
from httpx2 import Request, Response
from openai import AuthenticationError, RateLimitError

from routers.agent_router import next_step


# Author: Imran
class AgentSetupTests(unittest.TestCase):
    @patch.dict(os.environ, OPENROUTER_API_KEY="")
    @patch("routers.agent_router.OpenAI")
    def test_blank_key_stops_before_client_creation(self, client):
        with self.assertRaises(HTTPException) as error:
            next_step([])
        self.assertEqual(error.exception.status_code, 424)
        client.assert_not_called()

    @patch.dict(os.environ, OPENROUTER_API_KEY="test-only")
    @patch("routers.agent_router.OpenAI")
    def test_provider_errors_do_not_end_the_android_session(self, client):
        create = client.return_value.__enter__.return_value.chat.completions.create
        for failure, upstream, expected in [(AuthenticationError, 401, 424), (RateLimitError, 429, 429)]:
            with self.subTest(upstream=upstream):
                response = Response(upstream, request=Request("POST", "https://example.test"))
                create.side_effect = failure("provider detail", response=response, body=None)
                with self.assertRaises(HTTPException) as error:
                    next_step([])
                self.assertEqual(error.exception.status_code, expected)
                self.assertNotIn("provider detail", error.exception.detail)
