"""Author: Imran"""
import logging
import os

from fastapi import HTTPException
from openai import APIConnectionError, APIStatusError, APITimeoutError, OpenAI, OpenAIError

log = logging.getLogger("uvicorn.error")
FREE = "nvidia/nemotron-3.5-lightning:free"
BACKUP = "nvidia/nemotron-3.5-lightning"


def complete(messages, read_answer, *, tools=None, request_id="agent"):
    key = os.getenv("OPENROUTER_API_KEY", "").strip()
    if not key:
        raise HTTPException(424, "OpenRouter key not configured.")

    with OpenAI(api_key=key, base_url="https://openrouter.ai/api/v1", max_retries=0) as client:
        for model in (FREE, BACKUP):
            options = {"reasoning": {"effort": "low", "exclude": True}}
            if model == BACKUP:
                options["provider"] = {
                    "sort": "price", "max_price": {"prompt": 0.06, "completion": 0.20, "request": 0}
                }
            try:
                result = client.chat.completions.create(
                    model=model, messages=messages, tools=tools or [],
                    max_tokens=1024, timeout=8 if model == FREE else 12,
                    extra_body=options,
                )
                log.info("%s model=%s cost_usd=%s", request_id, model, getattr(result.usage, "cost", None))
                choice = result.choices[0]
                if choice.finish_reason == "content_filter" or choice.message.refusal:
                    raise HTTPException(502, "No answer available.")
                return read_answer(choice)
            except APIStatusError as error:
                status = error.status_code
                if status in (401, 402, 403):
                    raise HTTPException(424, "Check OpenRouter access and credit.") from None
                if status not in (404, 408, 429) and status < 500:
                    raise HTTPException(502, "Invalid model request.") from None
            except APITimeoutError:
                status = 504
            except (APIConnectionError, ValueError, IndexError, TypeError, AttributeError):
                status = 502
            except OpenAIError:
                raise HTTPException(502, "AI service unavailable.") from None
            log.warning("%s model=%s failed status=%s", request_id, model, status)

    if status == 429:
        raise HTTPException(429, "AI request limit reached.")
    if status in (408, 504):
        raise HTTPException(504, "Model timed out.")
    raise HTTPException(502, "AI service unavailable.")
