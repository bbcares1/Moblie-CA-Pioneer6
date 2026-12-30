from pathlib import Path

from dotenv import load_dotenv
from fastapi import FastAPI
from routers.chat_router import router
from routers.agent_router import router as agent_router

# Imran: a deployment's environment takes precedence over the local file.
load_dotenv(Path(__file__).with_name(".env"), override=False, encoding="utf-8-sig")

app = FastAPI(title="Wellness AI")
app.include_router(router)
app.include_router(agent_router)
