from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from routes import evaluation

app = FastAPI(
    title="Exam AI Evaluation Service",
    description="AI powered answer evaluation using Google Gemini",
    version="1.0.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"]
)

app.include_router(evaluation.router)

@app.get("/")
def root():
    return {"message": "Exam AI Service is running!"}