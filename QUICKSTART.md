# Quick Start Guide - DocuQuery

## 🚀 Getting Started (5 Minutes)

### Step 1: Get a FREE API Key (Choose ONE)

#### Option A: Google Gemini (Recommended - Easiest)
1. Go to https://aistudio.google.com/apikey
2. Sign in with Google
3. Click "Create API Key"
4. Copy the key

#### Option B: Groq (Also FREE)
1. Go to https://console.groq.com/
2. Sign up (takes 30 seconds)
3. Click "API Keys" → Create new key
4. Copy the key

> ⚠️ **Both are 100% FREE!** No credit card needed. No charges ever.

### Step 2: Start the AI Service (Python)
```bash
cd ai-service

# Create virtual environment
python -m venv venv

# Activate it (Windows)
.\venv\Scripts\activate

# Activate it (Mac/Linux)
source venv/bin/activate

# Install dependencies
pip install -r requirements.txt

# Create .env file
copy .env.example .env

# Edit .env and add your FREE API key:
# For Gemini: GEMINI_API_KEY=your_key
# For Groq: GROQ_API_KEY=your_key
# Set: LLM_PROVIDER=gemini (or groq)

# Run the service
python main.py
```

### Step 3: Start the Backend (Spring Boot)
Open a NEW terminal:
```bash
cd backend

# Run with Maven wrapper (auto-downloads Maven)
.\mvnw.cmd spring-boot:run   # Windows
./mvnw spring-boot:run       # Mac/Linux
```

### Step 4: Start the Frontend (React)
Open a NEW terminal:
```bash
cd frontend

# Install dependencies
npm install

# Start development server
npm start
```

### Step 5: Use the App!
1. Open http://localhost:3000
2. Register a new account
3. Upload a PDF
4. Start asking questions!

---

## 📝 API Endpoints

### AI Service (Port 8000)
- `GET /` - Health check
- `POST /ingest` - Upload PDF for processing
- `POST /query` - Ask question about document
- `DELETE /document/{id}` - Delete document

### Backend (Port 8080)
- `POST /api/auth/register` - Register user
- `POST /api/auth/login` - Login user
- `GET /api/documents` - List user's documents
- `POST /api/documents/upload` - Upload PDF
- `POST /api/chat/ask` - Ask question
- `GET /api/chat/history/{docId}` - Get chat history

---

## 🔧 Configuration

### AI Service (.env)
```
# Choose ONE of these FREE options:

# Option 1: Google Gemini (FREE)
GEMINI_API_KEY=your_key_here
LLM_PROVIDER=gemini

# Option 2: Groq (FREE)  
GROQ_API_KEY=your_key_here
LLM_PROVIDER=groq
```

### Backend (application.properties)
- H2 in-memory database (default)
- MySQL support (uncomment in properties)
- JWT secret for authentication
- AI service URL configuration

---

## 🐳 Docker (Optional)

Run everything with Docker:
```bash
# Create .env file with your GROQ_API_KEY
cp .env.example .env
# Edit .env and add your key

# Start all services
docker-compose up -d
```

---

## 📁 Project Structure
```
docuquery/
├── ai-service/          # Python FastAPI (RAG Pipeline)
│   ├── main.py          # API endpoints
│   ├── rag_pipeline.py  # Core RAG logic
│   └── config.py        # Settings
├── backend/             # Spring Boot
│   └── src/main/java/com/docuquery/
│       ├── controller/  # REST endpoints
│       ├── service/     # Business logic
│       ├── security/    # JWT auth
│       └── entity/      # JPA entities
├── frontend/            # React.js
│   └── src/
│       ├── pages/       # Login, Register, Dashboard
│       ├── context/     # Auth context
│       └── services/    # API calls
└── docker-compose.yml   # Container orchestration
```
