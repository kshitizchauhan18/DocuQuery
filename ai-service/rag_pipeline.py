"""
RAG Pipeline - The Core Intelligence Layer
Handles document ingestion, embedding, retrieval, and generation
"""
import os
from typing import Dict, List, Any
from io import BytesIO

# PDF Processing
from pypdf import PdfReader

# LangChain Components
from langchain.text_splitter import RecursiveCharacterTextSplitter
from langchain_community.embeddings import HuggingFaceEmbeddings
from langchain_community.vectorstores import Chroma
from langchain.prompts import PromptTemplate

# LLM Provider (FREE!)
from groq import Groq

from config import get_settings


class RAGPipeline:
    """
    RAG (Retrieval-Augmented Generation) Pipeline
    
    This class handles:
    1. Document Ingestion (PDF -> Chunks)
    2. Embedding Creation (Chunks -> Vectors)
    3. Vector Storage (ChromaDB)
    4. Retrieval (Question -> Relevant Chunks)
    5. Generation (Chunks + Question -> Answer)
    """
    
    def __init__(self):
        self.settings = get_settings()
        
        # Initialize Text Splitter for Chunking
        self.text_splitter = RecursiveCharacterTextSplitter(
            chunk_size=self.settings.chunk_size,
            chunk_overlap=self.settings.chunk_overlap,
            length_function=len,
            separators=["\n\n", "\n", " ", ""]
        )
        
        # Initialize Embeddings Model (FREE - runs locally)
        self.embeddings = HuggingFaceEmbeddings(
            model_name=self.settings.embedding_model,
            model_kwargs={'device': 'cpu'},
            encode_kwargs={'normalize_embeddings': True}
        )
        
        # Initialize Vector Store
        self.vector_store = Chroma(
            persist_directory=self.settings.chroma_persist_directory,
            embedding_function=self.embeddings
        )
        
        # Initialize LLM based on provider
        self._init_llm()
        
        # RAG Prompt Template (with optional conversation context)
        self.prompt_template = PromptTemplate(
            input_variables=["context", "question", "conversation"],
            template="""You are a helpful assistant that answers questions based ONLY on the provided context.
If the answer cannot be found in the context, try to provide a helpful response based on what is available.
For follow-up questions, use the conversation history to understand what the user is asking about.

{conversation}

Document Context:
{context}

Current Question: {question}

Answer (be detailed and helpful): """
        )
    
    def _init_llm(self):
        """Initialize Groq LLM (FREE!)"""
        if not self.settings.groq_api_key:
            print("⚠️  Warning: Groq API key not configured. Get FREE key at: https://console.groq.com/")
        self.groq_client = Groq(api_key=self.settings.groq_api_key) if self.settings.groq_api_key else None
    
    def _extract_text_from_pdf(self, pdf_content: bytes) -> str:
        """Extract text content from PDF bytes"""
        pdf_file = BytesIO(pdf_content)
        reader = PdfReader(pdf_file)
        
        text = ""
        for page in reader.pages:
            text += page.extract_text() + "\n"
        
        return text
    
    def ingest_document(self, pdf_content: bytes, document_id: str) -> int:
        """
        Ingest a PDF document into the vector store
        
        Args:
            pdf_content: Raw PDF bytes
            document_id: Unique identifier for the document
            
        Returns:
            Number of chunks created
        """
        # Step 1: Extract text from PDF
        text = self._extract_text_from_pdf(pdf_content)
        
        if not text.strip():
            raise ValueError("No text could be extracted from the PDF")
        
        # Step 2: Chunk the text
        chunks = self.text_splitter.split_text(text)
        
        # Step 3: Create metadata for each chunk
        metadatas = [
            {"document_id": document_id, "chunk_index": i}
            for i in range(len(chunks))
        ]
        
        # Step 4: Add to vector store with unique IDs
        ids = [f"{document_id}_chunk_{i}" for i in range(len(chunks))]
        
        self.vector_store.add_texts(
            texts=chunks,
            metadatas=metadatas,
            ids=ids
        )
        
        # Note: ChromaDB auto-persists in newer versions
        # self.vector_store.persist()
        
        return len(chunks)
    
    def _generate_with_groq(self, context: str, question: str, conversation: str = "") -> str:
        """Generate answer using Groq API (FREE Llama)"""
        if not self.groq_client:
            return "❌ Error: Groq API key not configured. Get your FREE key at: https://console.groq.com/"
        
        try:
            prompt = self.prompt_template.format(
                context=context, 
                question=question,
                conversation=conversation
            )
            
            chat_completion = self.groq_client.chat.completions.create(
                messages=[
                    {"role": "system", "content": "You are a helpful assistant that answers questions based on the provided document context. If this is a follow-up question, use the previous conversation to understand what the user is asking about."},
                    {"role": "user", "content": prompt}
                ],
                model=self.settings.groq_model,
                temperature=0.1,
                max_tokens=1024
            )
            
            return chat_completion.choices[0].message.content
        except Exception as e:
            print(f"Groq API Error: {str(e)}")
            return f"Error generating answer: {str(e)}"
    
    def query(self, question: str, document_id: str, conversation_context: str = None) -> Dict[str, Any]:
        """
        Query the RAG pipeline
        
        Args:
            question: User's question
            document_id: Single ID, comma-separated IDs, or "all"
            conversation_context: Previous Q&A for follow-up questions
            
        Returns:
            Dict containing answer, sources, and confidence
        """
        try:
            # Parse document IDs - support single, multiple, or all
            if document_id == "all" or not document_id:
                # Query all documents
                filter_dict = None
            elif "," in document_id:
                # Multiple documents - query each and combine results
                doc_ids = [d.strip() for d in document_id.split(",")]
                filter_dict = {"document_id": {"$in": doc_ids}}
            else:
                # Single document
                filter_dict = {"document_id": document_id}
            
            # Step 1: Retrieve relevant chunks
            if filter_dict:
                results = self.vector_store.similarity_search_with_relevance_scores(
                    query=question,
                    k=self.settings.top_k_results * 2,  # Get more results for multi-doc
                    filter=filter_dict
                )
            else:
                results = self.vector_store.similarity_search_with_relevance_scores(
                    query=question,
                    k=self.settings.top_k_results * 2
                )
            
            if not results:
                return {
                    "answer": "No relevant information found in the documents. Try uploading more documents or asking a different question.",
                    "sources": [],
                    "confidence": 0.0
                }
            
            # Step 2: Combine chunks into context
            context_parts = []
            sources = []
            total_score = 0
            
            for doc, score in results:
                doc_id = doc.metadata.get('document_id', 'Unknown')[:8]  # Short ID
                chunk_idx = doc.metadata.get('chunk_index', 'N/A')
                context_parts.append(f"[Doc {doc_id}]: {doc.page_content}")
                sources.append(f"Doc {doc_id} - Chunk {chunk_idx}")
                # Handle negative scores by using absolute value
                total_score += abs(score) if score < 0 else score
            
            context = "\n\n---\n\n".join(context_parts)
            avg_confidence = total_score / len(results) if results else 0
            # Normalize confidence to 0-1 range
            avg_confidence = min(1.0, max(0.0, avg_confidence))
            
            # Step 3: Prepare conversation context for follow-ups
            conv_text = ""
            if conversation_context:
                conv_text = f"Previous Conversation:\n{conversation_context}\n\n"
            
            # Step 4: Generate answer using Groq (FREE!)
            answer = self._generate_with_groq(context, question, conv_text)
            
            return {
                "answer": answer,
                "sources": sources,
                "confidence": round(avg_confidence, 3)
            }
        except Exception as e:
            print(f"Query Error: {str(e)}")
            import traceback
            traceback.print_exc()
            return {
                "answer": f"Error processing query: {str(e)}",
                "sources": [],
                "confidence": 0.0
            }
    
    def delete_document(self, document_id: str):
        """Delete all chunks associated with a document"""
        try:
            # Get all IDs for this document
            collection = self.vector_store._collection
            
            # Delete by metadata filter
            collection.delete(
                where={"document_id": document_id}
            )
            
            # Note: ChromaDB auto-persists in newer versions
            print(f"Successfully deleted document: {document_id}")
        except Exception as e:
            print(f"Error deleting document: {str(e)}")
            # Don't raise - document might not exist in vector store
