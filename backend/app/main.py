from datetime import datetime, timezone
from enum import Enum
from typing import List
from uuid import uuid4
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

app = FastAPI(title="IDEANOVA API", version="0.1.0", description="Prototype API; in-memory demo only")

class IdeaStatus(str, Enum):
    draft = "draft"
    submitted = "submitted"
    published = "published"

class IdeaCreate(BaseModel):
    owner_id: str = Field(min_length=3, max_length=80)
    title: str = Field(min_length=3, max_length=180)
    category: str = Field(min_length=2, max_length=80)
    short_description: str = Field(min_length=10, max_length=500)
    public_description: str = Field(min_length=10, max_length=5000)

class IdeaOut(IdeaCreate):
    id: str
    status: IdeaStatus
    created_at: datetime

ideas: List[IdeaOut] = []

@app.get("/health")
def health():
    return {"status": "ok", "prototype": True}

@app.get("/ideas", response_model=List[IdeaOut])
def list_ideas():
    return [i for i in ideas if i.status == IdeaStatus.published]

@app.post("/ideas", response_model=IdeaOut, status_code=201)
def create_idea(payload: IdeaCreate):
    # Prototype: submissions remain pending and are not publicly listed.
    item = IdeaOut(**payload.model_dump(), id=str(uuid4()), status=IdeaStatus.submitted, created_at=datetime.now(timezone.utc))
    ideas.append(item)
    return item

@app.post("/ideas/{idea_id}/publish")
def publish_idea(idea_id: str):
    # Demo endpoint only. Production must enforce admin authentication and authorization.
    for index, item in enumerate(ideas):
        if item.id == idea_id:
            updated = item.model_copy(update={"status": IdeaStatus.published})
            ideas[index] = updated
            return updated
    raise HTTPException(status_code=404, detail="Idea not found")
