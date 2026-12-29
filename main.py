from fastapi import FastAPI

app = FastAPI(title="VAM AI Backend")

@app.get("/")
def read_root():
    return {
        "service": "VAM AI Backend",
        "status": "online",
        "description": "Smart recruitment assistant for Belarus"
    }

@app.get("/health")
def health_check():
    return {"status": "ok"}
