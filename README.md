# PrepPulse AI – AI Interview Preparation Platform

A full-stack AI Interview Preparation Platform built with **React 18, TypeScript, Vite, Tailwind CSS, Java 21, Spring Boot 3.4, Spring AI (Gemini + Ollama), PostgreSQL + PGVector, Apache PDFBox/POI, and OpenPDF**.

---

## 1. Repository Structure

```text
PrepPulse-AI/
├── frontend/               # React + TypeScript + Vite SPA (Vercel)
│   ├── vercel.json         # SPA routing rewrites for Vercel
│   └── .env.example
├── backend/                # Java 21 + Spring Boot 3.4 REST API (Render)
│   ├── Dockerfile          # Multi-stage Maven + Temurin JRE 21 build
│   ├── .dockerignore
│   ├── .env.example
│   └── src/main/resources/
│       ├── application.yml       # Local development defaults
│       └── application-prod.yml  # Production profile (Render + Supabase)
├── render.yaml             # Render service blueprint
└── README.md
```

---

## 2. Local Development Setup

### Prerequisites
- **Node.js**: v20+
- **Java**: Java 21 LTS & Maven 3.9+
- **PostgreSQL 16+** with `pgvector` and `uuid-ossp` extensions enabled (`interview_prep_db`)
- **Ollama** (optional for local LLM fallback & 1024-dim embeddings via `mxbai-embed-large:latest`)

### Configure Local Environment Variables
1. Copy `backend/.env.example` to `backend/.env` and set your local values:
   - `SPRING_PROFILES_ACTIVE=default`
   - `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/interview_prep_db`
   - `SPRING_DATASOURCE_USERNAME=postgres`
   - `SPRING_DATASOURCE_PASSWORD=<your_local_pg_password>`
   - `GEMINI_API_KEY=<your_gemini_api_key>`
   - `JWT_SECRET=<your_local_jwt_secret>`
   - `CORS_ALLOWED_ORIGINS=http://localhost:3000,http://127.0.0.1:3000`
2. Copy `frontend/.env.example` to `frontend/.env` and set `VITE_API_BASE_URL=http://localhost:8080`.

### Run Backend & Frontend Locally
```powershell
# Terminal 1: Backend (http://localhost:8080)
.\run-backend.ps1

# Terminal 2: Frontend (http://localhost:3000)
.\run-frontend.ps1
```

---

## 3. Production Deployment Guide

### A. Database Setup (Supabase PostgreSQL + pgvector)
1. Create a Supabase project and open the **SQL Editor**.
2. Enable required extensions:
   ```sql
   CREATE EXTENSION IF NOT EXISTS "uuid-ossp" WITH SCHEMA public;
   CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;
   ```
3. Import the schema & data backup (preserving all 11 tables, constraints, indexes, sequences, and `vector_store` with `vector(1024)` + HNSW index) using the **Session Pooler** URI (IPv4 port `5432`).

### B. Backend Deployment (Render)
1. Create a **Web Service** on Render linked to the repository using **Docker** (`Root Directory: backend`, `Dockerfile Path: ./Dockerfile`).
2. Health Check Path: `/actuator/health`
3. Configure Environment Variables on Render:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `SPRING_DATASOURCE_URL=jdbc:postgresql://<supabase-session-pooler-host>:5432/postgres?sslmode=require`
   - `SPRING_DATASOURCE_USERNAME=postgres.<project-ref>`
   - `SPRING_DATASOURCE_PASSWORD=<supabase_db_password>`
   - `AI_PROVIDER=GEMINI`
   - `GEMINI_API_KEY=<newly_generated_gemini_api_key>`
   - `JWT_SECRET=<newly_generated_256bit_hex_secret>`
   - `CORS_ALLOWED_ORIGINS=https://<your-vercel-app>.vercel.app,https://*.vercel.app`

### C. Frontend Deployment (Vercel)
1. Import the repository in Vercel with **Root Directory**: `frontend` (`Framework Preset: Vite`, `Build Command: npm run build`, `Output Directory: dist`).
2. `frontend/vercel.json` automatically configures SPA route rewrites to `/index.html`.
3. Add Environment Variable in Vercel:
   - `VITE_API_BASE_URL=https://<your-render-backend>.onrender.com`
4. Deploy and update `CORS_ALLOWED_ORIGINS` on Render if your final Vercel URL differs.

---

## 4. End-to-End Architecture & Features
- **Resume Parsing & RAG:** Apache PDFBox 3.0.3 / POI 5.3.0 extract resume text $\rightarrow$ Gemini parses structured JSON $\rightarrow$ PostgreSQL stores profiles + PGVector stores `vector(1024)` embeddings for grounded question generation.
- **Assessment Modes:** Voice Mock Interview (Web Speech API + `MediaRecorder` + Gemini multimodal transcription), MCQ Diagnostic, and Combined Round enforcing a 60% Skills / 30% Projects / 10% DSA-Core CS distribution.
- **PDF Reports:** Server-generated 9-section A4 assessment reports using OpenPDF 2.0.3 (`GET /api/interview-sessions/{id}/report/pdf`).
