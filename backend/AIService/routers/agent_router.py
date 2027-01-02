"""Author: Imran. One model turn. Only the authenticated .NET API executes tools."""
import json
from typing import Literal

from fastapi import APIRouter
from pydantic import BaseModel, Field

from services.openrouter import complete

router = APIRouter()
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
    previous = {(item.call.name, item.call.days) for turn in turns for item in turn}
    checked = {name for name, _ in previous}
    ready = {"get_goals", "get_sleep_records", "get_exercise_records"} <= checked

    def read_calls(choice):
        if choice.finish_reason == "stop" and ready and not choice.message.tool_calls:
            return []
        tools = choice.message.tool_calls
        if choice.finish_reason != "tool_calls" or not tools or len(tools) > 3:
            raise ValueError("Incomplete agent turn")

        calls = []
        seen = previous.copy()
        for tool_call in tools:
            name = tool_call.function.name
            args = json.loads(tool_call.function.arguments)
            if not isinstance(args, dict):
                raise ValueError("Invalid tool arguments")
            if name == "save_recommendation":
                if not ready or len(tools) != 1 or set(args) != {"habit"} or args["habit"] not in HABITS:
                    raise ValueError("Invalid recommendation")
            elif name == "get_goals":
                if args:
                    raise ValueError("Unexpected goal arguments")
            elif set(args) != {"days"} or args["days"] not in (3, 7):
                raise ValueError("Invalid record window")

            call = ToolCall(id=tool_call.id, name=name, **args)
            lookup = (call.name, call.days)
            if lookup in seen:
                raise ValueError("Repeated lookup")
            seen.add(lookup)
            calls.append(call)
        return calls

    return complete(messages_for(turns), read_calls, tools=TOOLS)
