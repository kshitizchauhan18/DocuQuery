# DocuQuery: RAG-Based Knowledge Assistant

A hybrid microservices architecture combining Spring Boot for enterprise-grade orchestration and Python FastAPI for AI inference.

## 🏗️ Architecture

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   React.js      │────▶│   Spring Boot   │────▶│   FastAPI       │
│   Frontend      │     │   (Port 8080)   │     │   (Port 8000)   │
└─────────────────┘     └────────┬────────┘     └────────┬────────┘
                                 │                       │
                                 ▼                       ▼
                        ┌─────────────────┐     ┌─────────────────┐
                        │     MySQL       │     │    ChromaDB     │
                        │   (Port 3306)   │     │  (Vector Store) │
                        └─────────────────┘     └─────────────────┘
```

## 📁 Project Structure

```
docuquery/
├── ai-service/          # Python FastAPI - RAG Pipeline
├── backend/             # Spring Boot - Business Logic
├── frontend/            # React.js - User Interface
└── docker-compose.yml   # Container Orchestration
```

## 🚀 Quick Start

### 1. Start AI Service (Python)
```bash
cd ai-service
pip install -r requirements.txt
uvicorn main:app --reload --port 8000
```

### 2. Start Backend (Spring Boot)
```bash
cd backend
./mvnw spring-boot:run
```

### 3. Start Frontend (React)
```bash
cd frontend
npm install
npm start
```

## 🔑 Features

- **JWT Authentication** - Secure user login/registration
- **PDF Upload & Processing** - Extract and chunk documents
- **RAG Pipeline** - Retrieval-Augmented Generation for accurate answers
- **Chat History** - Persistent conversation storage
- **Vector Search** - ChromaDB for semantic similarity

## 📝 Resume Bullet Points

- Designed a hybrid microservices architecture using Spring Boot for orchestration and Python FastAPI for AI inference
- Implemented a RAG pipeline using LangChain and ChromaDB to process PDF documents, achieving <2s query latency
- Secured API endpoints using Spring Security & JWT with WebClient for async inter-service communication
- Optimized vector search accuracy using recursive chunking strategies to handle context window limits

## 🛠️ Tech Stack

| Layer | Technology |
|-------|------------|
| Frontend | React.js, Axios, TailwindCSS |
| Backend | Spring Boot 3, Spring Security, JWT |
| AI Service | Python, FastAPI, LangChain |
| Vector DB | ChromaDB |
| Database | MySQL |
| LLM | OpenAI GPT / Groq (Llama) |
