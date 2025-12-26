"""
DocuQuery AI Service - FastAPI Application
RAG Pipeline for Document Question Answering
"""
from fastapi import FastAPI, UploadFile, File, HTTPException, Form
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import Optional
import uvicorn

from rag_pipeline import RAGPipeline
from config import get_settings

# Initialize FastAPI app
app = FastAPI(
    title="DocuQuery AI Service",
    description="RAG-based Document Question Answering API",
    version="1.0.0"
)

# CORS Configuration - Allow Spring Boot backend to communicate
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:8080", "http://localhost:3000"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# RAG Pipeline - initialized lazily
rag_pipeline = None


@app.on_event("startup")
async def startup_event():
    global rag_pipeline
    print("Initializing RAG Pipeline...")
    rag_pipeline = RAGPipeline()
    print("RAG Pipeline initialized successfully!")


# Request/Response Models
class QuestionRequest(BaseModel):
    question: str
    document_id: str  # Can be single ID, comma-separated IDs, or "all"
    conversation_context: Optional[str] = None  # Previous Q&A for follow-ups


class AnswerResponse(BaseModel):
    answer: str
    sources: list[str]
    confidence: float


class IngestResponse(BaseModel):
    document_id: str
    chunks_created: int
    message: str


class HealthResponse(BaseModel):
    status: str
    llm_provider: str
    vector_store: str


# ============== API Endpoints ==============

@app.get("/", response_model=HealthResponse)
async def health_check():
    """Health check endpoint"""
    return HealthResponse(
        status="healthy",
        llm_provider="Groq (FREE)",
        vector_store="ChromaDB"
    )


@app.post("/ingest", response_model=IngestResponse)
async def ingest_document(
    file: UploadFile = File(...),
    document_id: str = Form(...)
):
    """
    Ingest a PDF document into the vector store
    
    - Extracts text from PDF
    - Chunks the text
    - Creates embeddings
    - Stores in ChromaDB
    """
    # Validate file type
    if not file.filename.endswith('.pdf'):
        raise HTTPException(status_code=400, detail="Only PDF files are supported")
    
    try:
        # Read file content
        content = await file.read()
        
        # Process document through RAG pipeline
        chunks_count = rag_pipeline.ingest_document(content, document_id)
        
        return IngestResponse(
            document_id=document_id,
            chunks_created=chunks_count,
            message=f"Successfully ingested {file.filename}"
        )
    
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Error processing document: {str(e)}")


@app.post("/query", response_model=AnswerResponse)
async def query_document(request: QuestionRequest):
    """
    Query documents using RAG
    
    - Supports single document, multiple documents (comma-separated), or all documents
    - Supports conversation context for follow-up questions
    """
    try:
        # Query the RAG pipeline
        result = rag_pipeline.query(
            question=request.question,
            document_id=request.document_id,
            conversation_context=request.conversation_context
        )
        
        return AnswerResponse(
            answer=result["answer"],
            sources=result["sources"],
            confidence=result["confidence"]
        )
    
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Error querying document: {str(e)}")


@app.delete("/document/{document_id}")
async def delete_document(document_id: str):
    """Delete a document from the vector store"""
    try:
        rag_pipeline.delete_document(document_id)
        return {"message": f"Document {document_id} deleted successfully"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Error deleting document: {str(e)}")


if __name__ == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=False)
