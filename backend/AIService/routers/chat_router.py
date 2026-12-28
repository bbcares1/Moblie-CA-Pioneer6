from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field

from services.chatbot import generate_reply

router = APIRouter()


class Turn(BaseModel):
    question: str = Field(min_length=1, max_length=1000)
    reply: str = Field(min_length=1, max_length=4000)


class ChatRequest(BaseModel):
    requestId: str = Field(pattern=r"^[a-zA-Z0-9:._-]{1,100}$")
    system: str = Field(min_length=1, max_length=8000)
    message: str = Field(min_length=1, max_length=1000, pattern=r"\S")
    history: list[Turn] = Field(default_factory=list, max_length=5)


class ChatResponse(BaseModel):
    reply: str
    requestId: str


@router.post("/chat")
def chat(request: ChatRequest) -> ChatResponse:
    system = request.system + "\nReturn a JSON object with only the final answer in reply."
    messages = [{"role": "system", "content": system}]
    # Leave room for the current records and question even after long multi-turn chats.
    budget = 12000 - len((system + request.message).encode())
    recent = []
    for turn in reversed(request.history):
        budget -= len((turn.question + turn.reply).encode())
        if budget < 0:
            break
        recent.append(turn)
    for turn in reversed(recent):
        messages.append({"role": "user", "content": turn.question})
        messages.append({"role": "assistant", "content": turn.reply})
    messages.append({"role": "user", "content": request.message})
    try:
        reply = generate_reply(messages, request.requestId)
    except TimeoutError:
        raise HTTPException(504, "Model timed out.") from None
    except (OSError, ValueError):
        raise HTTPException(502, "Local model unavailable.") from None
    return ChatResponse(reply=reply, requestId=request.requestId)
