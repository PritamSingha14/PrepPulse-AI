# 🚀 PrepPulse AI — AI-Powered Interview Preparation Platform
Created By Pritam Kumar Singha

<p align="center">
  <b>Practice smarter. Prepare confidently. Get interview-ready.</b>
</p>


PrepPulse AI is an intelligent interview preparation platform that transforms your resume into a personalized interview experience. It analyzes your skills, projects, and experience to generate relevant questions, simulate real-world interview scenarios, evaluate your answers, and identify areas where you need improvement.

Unlike traditional interview preparation platforms that provide the same questions to everyone, PrepPulse AI focuses on the candidate's actual profile and learning progress.

---

## 🌐 Live Application

**Try PrepPulse AI:** [Open Live Website](https://preppulse-ai-five.vercel.app)
<img width="1853" height="1003" alt="Screenshot 2026-11-27 190523" src="https://github.com/user-attachments/assets/3f403da3-292d-4095-9d8b-b0a000a0c02c" />


Upload your resume, choose your interview preferences, practise technical questions, and receive personalized feedback.

> Note: The application is deployed using free-tier hosting services. The first request after a period of inactivity may take longer because the backend can spin down. Subsequent requests should be faster once the service is awake.

---

### 🐳 Backend Docker Image

The Spring Boot backend is containerized using Docker
and published on Docker Hub.

**Docker Hub Repository:**
[View Backend Docker Image](https://hub.docker.com/repository/docker/pritamsingha/preppulse-ai/general)

docker push pritamsingha/preppulse-ai:tagname

Remember when run don't forget to add environment variable such at database url,password,name

```text
docker run -d ^
  --name preplus ^
  -p 8080:8080 ^
  -e PORT=8080 ^
  -e SPRING_PROFILES_ACTIVE=prod ^
  -e SPRING_DATASOURCE_URL="YOUR_JDBC_DATABASE_URL" ^
  -e SPRING_DATASOURCE_USERNAME="YOUR_DATABASE_USERNAME" ^
  -e SPRING_DATASOURCE_PASSWORD="YOUR_DATABASE_PASSWORD" ^
  pritamsingha/preppulse-ai:latest


```
**Pull the image:**


# 📌 1. Introduction — Why PrepPulse AI?

Preparing for a technical interview is not just about memorizing questions. Candidates need to understand their own projects, explain technical decisions, identify weak areas, and practise answering questions under realistic interview conditions.

PrepPulse AI addresses this problem by combining resume intelligence, Retrieval-Augmented Generation (RAG), AI-powered evaluation, and personalized learning recommendations.

### 🎯 Why use PrepPulse AI?

- **Resume-based preparation:** Questions are generated using the candidate's actual skills, projects, technologies, and experience.
- **Real-world scenarios:** Practise questions based on practical situations rather than only theoretical definitions.
- **Personalized difficulty:** Choose the difficulty level and customize your interview experience.
- **Detailed evaluation:** Understand what was correct, what was missing, and how to improve your answer.
- **Skill-gap identification:** Discover weak technical areas and focus on improving them.
- **Continuous improvement:** Use previous interview performance to guide future practice.
- **Project deep-dive:** Practise explaining your projects and answering technical follow-up questions.
- <img width="1450" height="852" alt="Screenshot 2026-11-27 190600" src="https://github.com/user-attachments/assets/b9f4eb2e-6943-47a6-9293-9e77cc51fc6e" />


The main goal is simple: **make interview preparation personalized, practical, and measurable.**

---

# ✨ 2. Key Features

### 2.1 Resume Intelligence & Skill Extraction

Upload your resume in PDF or DOCX format.

PrepPulse processes the resume and extracts relevant information, including:

- Technical skills and programming languages
- Frameworks and technologies
- Academic qualifications
- Projects and their technical details
- Experience and relevant achievements
- <img width="1627" height="901" alt="Screenshot 2026-11-27 190618" src="https://github.com/user-attachments/assets/1dcc657a-ba7f-4fa2-a28f-e570c066e6e3" />


The extracted information becomes the foundation for personalized interview preparation.

### 2.2 Resume-Based AI Interview

Instead of asking generic questions, PrepPulse generates questions according to the candidate's resume and selected target role.

**Example:**

Suppose a resume contains:

- Java
- Spring Boot
- PostgreSQL
- Online Banking System project
- <img width="1742" height="667" alt="Screenshot 2026-11-27 190632" src="https://github.com/user-attachments/assets/65dbe9d5-df0a-4199-bdac-18ee996871c1" />


The platform can generate questions such as:

- How does HashMap work internally in Java?
- How would you secure REST APIs in Spring Boot?
- How did you design the database for your banking project?
- How would you handle concurrent transactions in a banking application?

Questions are designed to connect technical knowledge with the candidate's actual experience.

### 2.3 Custom Interview Configuration

Candidates can customize their preparation according to their requirements.

- Select a target job role.
- Choose interview difficulty.
- Select relevant technical topics.
- Configure the number of questions.
- Practise through different interview modes.

### 2.4 Multiple Practice Modes

**Mock Interview Mode**

Practise answering questions in an interview-style environment, including voice-based interaction where supported.

**Exam Mode**

Attempt technical MCQs with configurable question counts, such as 10, 25, or 50.

**Combined Practice**

Use both interview and exam practice to evaluate theoretical knowledge and practical understanding.

### 2.5 AI-Powered Answer Evaluation

After submitting an answer, the AI evaluates it based on relevant technical concepts.

The evaluation can include:

- Answer correctness
- Technical accuracy
- Missing concepts
- Explanation quality
- Suggested improvements
- Sample or ideal answer

The purpose is not simply to give a score, but to explain how the candidate can improve.

### 2.6 Skill Gap Analysis

PrepPulse identifies areas that need more attention.

Example skill categories:

- Java and OOP
- Data Structures and Algorithms
- SQL and Database Management
- Spring Boot
- REST APIs
- Project Knowledge

Candidates can use this analysis to focus their preparation on weaker topics.

### 2.7 Personalized Improvement Plan

Based on interview performance, PrepPulse generates an improvement plan containing:

- Weak technical topics
- Concepts to revise
- Recommended practice areas
- Suggested learning resources
- Actionable next steps

### 2.8 Interview History & Performance Tracking

Logged-in users can revisit previous sessions and track their preparation progress.

This helps candidates understand whether their performance is improving over time.

### 2.9 Project Deep-Dive

A project is often one of the most important parts of a technical interview.

PrepPulse can generate project-focused questions and follow-up questions to help candidates explain their architecture, technologies, implementation choices, and technical challenges.

---

# 🧠 3. AI Architecture — Gemini + Groq + Ollama

PrepPulse uses multiple AI providers with different responsibilities rather than depending on a single model for every operation.

| AI Provider | Responsibility |
|---|---|
| Google Gemini | Resume embeddings and embedding-based retrieval support |
| Groq | Interview questions, answer evaluation, and improvement plans |
| Ollama | Local AI execution during development |

### 3.1 Google Gemini — Resume Embeddings

Gemini's `gemini-embedding-001` model converts resume text chunks into numerical vector representations.

These embeddings allow the application to retrieve relevant resume information using semantic similarity rather than relying only on exact keyword matching.

**Why use embeddings?**

For example, a candidate's resume may mention "developed RESTful services using Spring Boot." A semantic search can retrieve this information even when a query uses different but related wording.

### 3.2 Groq — AI Interview Intelligence

Groq provides fast inference through its OpenAI-compatible API.

The configured model is:

`llama-3.3-70b-versatile`

Groq is used for:

- Generating personalized interview questions
- Evaluating candidate answers
- Identifying missing technical concepts
- Generating improvement plans
- Supporting AI-powered resume extraction workflows

### 3.3 Ollama — Local AI Development

Ollama provides a way to run supported AI models locally.

It is retained for local development and testing, allowing the application to work with locally hosted models without depending entirely on external AI APIs.

The local configuration can use Ollama for chat and embeddings, while production uses Groq for chat and Gemini for embeddings.

### 3.4 AI Provider Fallback

Reliability is important when an application depends on external AI APIs.

The current production implementation supports controlled fallback:

**Groq → Gemini**

If Groq encounters an eligible temporary failure, such as a rate limit, timeout, server error, or network failure, the application can attempt Gemini for the chat operation when fallback is enabled.

The implementation avoids unlimited retry loops and does not automatically route embedding requests to Groq.

**Important:** Gemini embeddings remain Gemini-only. The current implementation does not establish bidirectional Gemini → Groq chat fallback.

If both chat providers fail, the application should report an error instead of silently returning misleading results.

---

# ⚙️ 4. Backend Architecture & Request Flow

The backend is the core of PrepPulse AI. It is responsible for authentication, resume processing, AI orchestration, vector retrieval, interview management, answer evaluation, and result generation.

### 4.1 Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend programming language |
| Spring Boot 3.4.2 | Backend application framework |
| Spring AI 1.0.0-M6 | AI model integration and orchestration |
| Spring Security | Application security |
| JWT | Token-based authentication |
| Spring Data JPA / Hibernate | Database interaction |
| PostgreSQL | Relational data storage |
| pgvector | Vector storage and similarity search |
| Gemini API | Resume embeddings |
| Groq API | AI chat and generation |
| Ollama | Local AI development |
| Maven | Dependency management and build |
| Docker | Backend containerization |

### 4.2 Complete Resume-to-Interview Flow

```mermaid
flowchart TD
    A[User uploads PDF / DOCX] --> B[Spring Boot REST API]
    B --> C[Resume Text Extraction]
    C --> D[Structured Profile Extraction]
    D --> E[Resume Chunking]
    E --> F[Gemini Embedding Model]
    F --> G[Supabase PostgreSQL + pgvector]
    G --> H[Candidate Profile Ready]
    H --> I[User Configures Interview]
    I --> J[Retrieve Relevant Resume Context]
    J --> K[Groq Chat Model]
    K --> L[Personalized Interview Questions]
    L --> M[Candidate Submits Answer]
    M --> N[Groq Answer Evaluation]
    N --> O[Score + Feedback + Missing Concepts]
    O --> P[Skill Gap Analysis]
    P --> Q[Personalized Improvement Plan]
    Q --> R[Save Results and History]
```

### 4.3 How the Backend Works

**Step 1 — Resume Upload**

The frontend sends the resume to a Spring Boot REST endpoint. The backend validates and processes the uploaded PDF or DOCX file.

**Step 2 — Text Extraction**

The resume parsing layer extracts readable text and prepares structured candidate information.

**Step 3 — Chunking and Embedding**

The resume content is divided into smaller chunks. Gemini converts those chunks into 1024-dimensional embeddings.

**Step 4 — Vector Storage**

The embeddings and associated metadata are stored in PostgreSQL using pgvector.

This allows the backend to retrieve relevant resume content through vector similarity search.

**Step 5 — Interview Configuration**

The candidate selects the target role, difficulty, interview mode, topics, and other available preferences.

**Step 6 — Context Retrieval (RAG)**

The backend retrieves relevant resume information from the vector store and uses it as context for AI generation.

This is the Retrieval-Augmented Generation (RAG) workflow.

**Step 7 — AI Question Generation**

The backend sends the relevant context and interview instructions to the configured chat provider, Groq in production.

**Step 8 — Answer Evaluation**

The candidate submits an answer. The backend sends the question, relevant context, and submitted answer to the AI evaluation workflow.

**Step 9 — Performance Analysis**

The application processes evaluation results to identify weak areas and generate improvement recommendations.

**Step 10 — Persistence and Reporting**

Interview sessions, questions, answers, feedback, and performance information are persisted in PostgreSQL. The application can then display history and generate interview reports.

---

# 🏗️ 5. Project Structure

The repository is organized into separate frontend and backend applications.

```text
PrepPulse-AI/
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── hooks/
│   │   ├── context/
│   │   └── ...
│   ├── package.json
│   ├── vite.config.ts
│   └── ...
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── ...
│   │   │   │       ├── controller/
│   │   │   │       ├── service/
│   │   │   │       ├── repository/
│   │   │   │       ├── entity/
│   │   │   │       ├── dto/
│   │   │   │       ├── config/
│   │   │   │       └── ...
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── application-prod.yml
│   │   └── test/
│   ├── Dockerfile
│   └── pom.xml
│
├── .gitignore
├── README.md
└── render.yaml
```

*Note: This is a simplified architectural overview. The actual package names and files may differ.*

### Backend Layer Responsibilities

| Layer | Responsibility |
|---|---|
| Controller | Exposes REST APIs and handles HTTP requests |
| Service | Contains business logic and orchestrates workflows |
| Repository | Handles database operations |
| Entity | Represents persistent database models |
| DTO | Transfers structured data between frontend and backend |
| Config | Configures security, AI providers, vector storage, and application beans |
| Test | Verifies application logic and integration wiring |

This layered architecture separates API handling, business logic, persistence, and AI integration, making the backend easier to maintain and extend.

---

# 🖥️ 6. Application Screenshots

Here are some screenshots of PrepPulse AI in action.

### Dashboard

<img width="1853" height="1003" alt="Screenshot 2026-11-27 190523" src="https://github.com/user-attachments/assets/d6065dae-3df4-414b-bee4-f62a22793016" />


### Resume Upload & Analysis

<img width="1232" height="671" alt="Screenshot 2026-11-27 191108" src="https://github.com/user-attachments/assets/44be4992-180a-4495-964b-a7bbf8a0acdb" />


### Interview Configuration
<img width="1117" height="812" alt="Screenshot 2026-11-27 191229" src="https://github.com/user-attachments/assets/a9833b70-a03a-4ff8-9483-55b9a47e799d" />


<img width="833" height="561" alt="Screenshot 2026-11-27 191213" src="https://github.com/user-attachments/assets/f002da7d-4d4f-4a19-b27b-932a75f786fd" />


### AI Interview Practice

<img width="1195" height="895" alt="Screenshot 2026-11-27 191320" src="https://github.com/user-attachments/assets/5324870d-9fa4-4769-934e-0c62dca7b6b3" />
<img width="1072" height="732" alt="Screenshot 2026-11-27 191455" src="https://github.com/user-attachments/assets/bc107950-549b-4c9f-a864-eacec875fa61" />



### Answer Evaluation & Feedback

<img width="1076" height="907" alt="Screenshot 2026-11-27 195238" src="https://github.com/user-attachments/assets/0040d5cc-514b-472c-8405-4a4c25a7aff7" />
<img width="1020" height="872" alt="Screenshot 2026-11-27 195221" src="https://github.com/user-attachments/assets/423b89eb-2547-4230-9fcd-a2abc8b04aeb" />



### Skill Gap Analysis & Improvement Plan

<img width="1111" height="880" alt="Screenshot 2026-11-27 195206" src="https://github.com/user-attachments/assets/d0506bd0-f816-4ed7-88d1-d49f0b16b9ed" />



# 🚀 7. Installation & Local Setup

### Prerequisites

- Java 21
- Maven
- Node.js and npm
- PostgreSQL with pgvector extension
- Gemini API key
- Groq API key (for Groq chat)
- Ollama (optional, for local AI execution)

### Step 1 — Clone the repository

```bash
git clone https://github.com/PritamSingha14/PrepPulse-AI.git

cd PrepPulse-AI
```

### Step 2 — Configure the Backend

Navigate to the backend directory:

```bash
cd backend
```

Configure your local database and AI provider credentials using environment variables or your local configuration.

Example production-style AI configuration:

```properties
AI_PROVIDER=GROQ
EMBEDDING_PROVIDER=GEMINI
GROQ_MODEL=llama-3.3-70b-versatile
```

For local Ollama development, use the local configuration supplied by the project.

**Never commit API keys, database passwords, or JWT secrets to GitHub.**

### Step 3 — Start the Backend

```bash
mvn spring-boot:run
```

The backend runs on:

```text
http://localhost:8080
```

### Step 4 — Start the Frontend

Open a new terminal:

```bash
cd frontend

npm install

npm run dev
```

The Vite development server will display the local frontend URL in the terminal.

Configure `VITE_API_BASE_URL` to point to your local backend.

---

# ☁️ 8. Deployment Architecture

PrepPulse AI uses separate hosting services for the frontend and backend.

| Component | Platform | Responsibility |
|---|---|---|
| Frontend | Vercel | React application hosting |
| Backend | Render | Spring Boot API hosting |
| Database | Supabase | PostgreSQL and pgvector |
| AI Chat | Groq | AI generation and evaluation |
| Embeddings | Google Gemini | Resume vector generation |

### Production AI Configuration

```properties
SPRING_PROFILES_ACTIVE=prod
AI_PROVIDER=GROQ
EMBEDDING_PROVIDER=GEMINI
GROQ_MODEL=llama-3.3-70b-versatile
GROQ_GEMINI_FALLBACK_ENABLED=true
```

Sensitive values such as API keys, JWT secrets, and database credentials are configured through Render environment variables rather than committed to the repository.

---

# ⚠️ 9. Current Limitations

PrepPulse AI is deployed using free-tier hosting and API plans. There are a few practical limitations:

### 9.1 Render Free-Tier Cold Starts

The Render free web service can spin down after approximately 15 minutes without incoming requests.

As a result:

- The first request after inactivity may take longer.
- The backend needs time to wake up.
- Subsequent requests are generally faster once the service is running.

This is a hosting limitation, not necessarily an AI processing issue.

### 9.2 Free-Tier API Usage

The project currently uses free-tier API access where available for Gemini and Groq.

Free API plans may have:
- Request-per-minute limits
- Daily usage limits
- Token limits
- Model availability restrictions

These limits can change depending on the provider's policies.

### 9.3 AI Response Time

Response speed depends on the selected model, prompt size, API availability, network latency, and the amount of resume context retrieved.

### 9.4 Local Ollama Requirement

Ollama requires a locally running Ollama service and compatible models. It is intended for local development rather than the current cloud production deployment.

---

# 🔮 10. Future Improvements

Potential future enhancements include:

- More AI provider integrations and improved bidirectional chat fallback.
- Production hosting without free-tier cold starts.
- Advanced interview analytics and progress visualization.
- More detailed project-specific follow-up questions.
- Additional programming languages and job-role templates.
- Improved voice interview experience.
- More advanced resume intelligence and skill recommendations.
- Automated test coverage for end-to-end AI workflows.

---

# 👨‍💻 11. Engineering Highlights

PrepPulse AI demonstrates practical backend engineering concepts beyond basic CRUD operations.

Key technical areas include:

- RESTful API design using Spring Boot
- JWT-based authentication and authorization
- Layered architecture and separation of concerns
- AI provider integration using Spring AI
- Custom embedding model integration
- Retrieval-Augmented Generation (RAG)
- Vector similarity search using pgvector
- Resume processing and structured data extraction
- AI provider selection and controlled fallback
- Persistent interview history and performance tracking
- Docker-based backend deployment
- Production configuration and environment-based secrets
- Unit testing and provider wiring verification

The project demonstrates how traditional backend technologies can be combined with modern AI services to build a practical, end-to-end application.

---

# 🤝 12. Contributing

Suggestions, bug reports, and contributions are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Make your changes.
4. Test your changes.
5. Submit a pull request.

---

# 📄 License

MIT License

Copyright (c) 2026 Pritam Singha

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

<p align="center">
  <b>PrepPulse AI — Turn your resume into your interview preparation strategy.</b>
  <br/>
  Built with Java, Spring Boot, Spring AI, PostgreSQL, pgvector, Gemini, Groq, and React.
</p>
