"""Author: Imran. One model turn. Only the authenticated .NET API executes tools."""
import json
import logging
import os
from typing import Literal

from fastapi import APIRouter, HTTPException
from openai import AuthenticationError, OpenAI, OpenAIError, RateLimitError
from pydantic import BaseModel, Field

router = APIRouter()
log = logging.getLogger("uvicorn.error")
MODEL = "nvidia/nemotron-3.5-lightning:free"
SYSTEM = """Review the user's sleep and exercise goals. Use the tools for all facts.
Check both goals against recent daily totals. Start with a short period. Missing days
are unknown, not zero. Each result should guide what you look up next.
When an average is below goal or there are too few entries, look further back
for that metric before deciding. Do not repeat an identical lookup.
If at least three days support a gap, choose one practical habit for that gap
using save_recommendation. Request it alone. The user still needs to approve.
If goals are met or evidence is insufficient, stop without saving.
Never diagnose, prescribe, change goals or invent data. Keep your answer short."""


# Author: Imran
def tool(name, description, properties):
    return {"type": "function", "function": {
        "name": name, "description": description,
        "parameters": {"type": "object", "properties": properties,
                       "required": list(properties), "additionalProperties": False}
    }}


WINDOW = {"days": {"type": "integer", "enum": [3, 7],
                   "description": "Calendar days ending today. Use 7 for more context."}}
HABITS = ["sleep_wind_down", "sleep_routine", "exercise_walk", "exercise_break"]
TOOLS = [
    tool("get_goals", "Read this session's sleep hours and exercise minutes targets.", {}),
    tool("get_sleep_records", "Check sleep against the goal. Returns days logged, mean hours and days met.", WINDOW),
    tool("get_exercise_records", "Check activity against the goal. Returns days logged, mean minutes and days met.", WINDOW),
    tool("save_recommendation", "Request approval to save one habit for a goal with a sustained gap.", {
        "habit": {"type": "string", "enum": HABITS, "description": "The most useful habit for this user."}
    }),
]


# Author: Imran
class ToolCall(BaseModel):
    id: str = Field(min_length=1, max_length=160)
    name: Literal["get_goals", "get_sleep_records", "get_exercise_records", "save_recommendation"]
    days: Literal[3, 7] | None = None
    habit: str | None = None


# Author: Imran
class Observation(BaseModel):
    call: ToolCall
    result: dict[str, float | None]


# Author: Imran
def messages_for(turns):
    messages = [{"role": "system", "content": SYSTEM},
                {"role": "user", "content": "Review my recent sleep and exercise goals."}]
    for turn in turns:
        calls = []
        for item in turn:
            call = item.call
            args = {} if call.days is None else {"days": call.days}
            calls.append({"id": call.id, "type": "function",
                          "function": {"name": call.name, "arguments": json.dumps(args)}})
        messages.append({"role": "assistant", "tool_calls": calls})
        for item in turn:
            messages.append({"role": "tool", "tool_call_id": item.call.id,
                             "content": json.dumps(item.result)})
    return messages


# Author: Imran
@router.post("/agent/step")
def next_step(turns: list[list[Observation]]) -> list[ToolCall]:
    key = os.getenv("OPENROUTER_API_KEY", "").strip()
    if not key:
        raise HTTPException(424, "OpenRouter key not configured.")
    try:
        with OpenAI(api_key=key, base_url="https://openrouter.ai/api/v1",
                    timeout=22, max_retries=0) as client:
            response = client.chat.completions.create(
                model=MODEL, messages=messages_for(turns), tools=TOOLS,
                max_tokens=1024, extra_body={"reasoning": {"effort": "low", "exclude": True}}
            )
        log.info("Agent model cost (USD) %s", getattr(response.usage, "cost", None))
        choice = response.choices[0]
        if choice.finish_reason == "stop" and not choice.message.refusal:
            return []
        if choice.finish_reason != "tool_calls" or not choice.message.tool_calls:
            raise ValueError("Incomplete turn")
        calls = []
        for call in choice.message.tool_calls:
            args = json.loads(call.function.arguments)
            if not isinstance(args, dict) or args.keys() - {"days", "habit"}:
                raise ValueError("Invalid tool arguments")
            calls.append(ToolCall(id=call.id, name=call.function.name, **args))
        return calls
    except AuthenticationError:
        # A provider credential failure must never sign the Android user out.
        raise HTTPException(424, "OpenRouter rejected the API key.") from None
    except RateLimitError:
        raise HTTPException(429, "The free model is rate limited.") from None
    except (OpenAIError, ValueError, IndexError, TypeError, AttributeError) as error:
        log.warning("Agent turn failed (%s, %s)", type(error).__name__, getattr(error, "status_code", None))
        raise HTTPException(502, "Unable to complete the agent turn.") from None
