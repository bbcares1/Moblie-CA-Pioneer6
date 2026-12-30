from fastapi import FastAPI
from routers.chat_router import router
from routers.agent_router import router as agent_router

app = FastAPI(title="Wellness AI")
app.include_router(router)
app.include_router(agent_router)
