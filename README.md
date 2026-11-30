# RAG Document & Knowledge Assistant

A **100% local, privacy-first, self-hosted Retrieval-Augmented Generation (RAG)** web application that allows users and enterprises to upload large PDF documents and ask questions without hitting LLM token limits or sending confidential data to external cloud servers.

---

## 1. Purpose & Problem Solved
- **Bypassing Token Limits:** Instead of sending entire multi-hundred-page PDFs into an LLM prompt, documents are parsed page-by-page, split into semantic chunks, vectorized, and queried dynamically so only the most relevant excerpts are sent to the model.
- **Enterprise Data Privacy (Zero Cloud Dependency):** All document parsing, vector storage, embeddings, and LLM inference run strictly on local infrastructure using **Ollama** and **PostgreSQL (`pgvector`)** — zero external API calls, zero subscription costs.
- **Hallucination Prevention & Verifiability:** Every answer is strictly grounded in uploaded document excerpts with exact **file name and page number citations**; when information is absent, the system refuses to guess.

---

## 2. Technology Stack
- **Backend:** Java 21, Spring Boot 3.4.5, Spring AI 1.0.0, Spring Data JPA, Apache PDFBox 3
- **Frontend:** React 19, TypeScript 5.8, Vite 6, Tailwind CSS 4, Lucide Icons
- **Database & Vector Store:** PostgreSQL 16 + `pgvector` (Docker, HNSW index, Cosine distance, 1024-dim vectors)
- **Local AI Models (Ollama, GPU-accelerated):**
  - **Chat / Reasoning LLM:** `llama3.1:8b` (`temperature: 0.1` for deterministic, grounded answers)
  - **Multilingual Embedding Model:** `bge-m3` (100+ languages, enables cross-lingual retrieval)

---

## 3. System Architecture

```text
[ React + TypeScript UI (Port 5173) ]
  • Drag & Drop PDF Uploader, Document Scope Filter, Markdown Renderer
  • Light/Dark Theme, TR/EN Localization, Expandable Source Citation Cards
                     │  REST API (/api/*)
                     ▼
[ Spring Boot + Spring AI Backend (Port 8080) ]
  ├── PdfFileValidator        -> Extension, MIME, %PDF- magic-byte, encryption & corruption checks
  ├── PdfIngestionService     -> Page-level PDFBox extraction, TokenTextSplitter, 32-chunk GPU batching
  ├── ContentGuardService     -> Unicode TR/EN prompt-injection & inappropriate content guardrails
  ├── RetrievalService        -> Overview stratified sampling + Hybrid search (PGVector + SQL ILIKE)
  ├── RagChatService          -> Conversational query rewriting, cross-lingual translation, strict grounding
  ├── ChatHistoryService      -> Persistent chat history & follow-up memory window
  └── GlobalExceptionHandler  -> Centralized HTTP 400/404/413/415/422/503 user-friendly error responses
                     │
        ┌────────────┴────────────┐
        ▼                         ▼
[ PostgreSQL 16 + pgvector ]  [ Ollama (Port 11434) ]
  • vector_store (HNSW)         • bge-m3 (Embeddings)
  • uploaded_documents          • llama3.1:8b (Chat)
  • chat_messages
```

---

## 4. Key Engineering Features
1. **Strict Grounding & Citation Cards:** A unified, instruction-hardened system prompt enforces document-only answers with `[filename.pdf, Page X]` citations. If the LLM detects insufficient context, the response is flagged as ungrounded (`grounded: false`) without misleading citations.
2. **Overview & Hybrid Cross-Lingual Retrieval:**
   - Broad questions (*"What is this document about?"*, *"Bu PDF ne anlatıyor?"*) trigger **stratified overview sampling** (intro pages + evenly spaced chunks across the full PDF).
   - Specific questions trigger **single-step conversational query rewriting & cross-lingual translation**, combining `pgvector` semantic search with PostgreSQL keyword search (`ILIKE`) to catch exact technical terms and acronyms.
   - PDFs in **any language** can be queried in **Turkish or English**, with answers translated into the selected UI language.
3. **Persistent Chat History & Follow-Up Memory:** Messages and source cards are persisted in PostgreSQL (`chat_messages`) across page reloads, while the latest conversation window resolves pronouns in follow-up questions without weakening grounding rules.
4. **Defense-in-Depth Validation & Guardrails:** Rejects non-PDF files, renamed executables (magic-byte `%PDF-` check), oversized/corrupted/encrypted/image-only PDFs, prompt-injection attempts, and harmful queries with clear UI feedback.
5. **Modern UX:** Light/Dark mode (`localStorage` persisted), instant TR/EN UI switching, safe custom Markdown rendering, and subtle UX guidance for optimal query accuracy.

---

## 5. Quick Start

```powershell
# 1. Start PostgreSQL + pgvector (port 5433)
docker compose up -d

# 2. Pull free local Ollama models (one-time)
ollama pull llama3.1:8b
ollama pull bge-m3

# 3. Run Backend (port 8080) & Frontend (port 5173)
mvn -f backend/pom.xml spring-boot:run
npm --prefix frontend run dev
```

Open `http://localhost:5173` in your browser. Run unit tests anytime with `mvn -f backend/pom.xml test`.
