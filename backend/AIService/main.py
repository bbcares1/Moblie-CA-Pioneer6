from fastapi import FastAPI
from routers.chat_router import router

app = FastAPI(title="Wellness AI")
app.include_router(router)
