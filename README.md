# ⚡ DocuAI — AI-Powered Document & Multimedia Q&A

A full-stack web application that lets you upload PDF documents, audio, and video files and interact with them using an AI chatbot powered by OpenAI GPT-4 and Whisper.

---

## 🚀 Features

| Feature | Description |
|---|---|
| 📄 PDF Upload & Extraction | Upload PDFs; text extracted via Apache PDFBox |
| 🎙 Audio/Video Transcription | Transcribe MP3, WAV, MP4, MOV, AVI via OpenAI Whisper |
| 🤖 AI Q&A Chatbot | Ask questions about your documents using GPT-4 |
| 📝 Auto Summarisation | Automatic AI-generated summaries for all uploads |
| ⏱ Timestamp Extraction | Find when a topic is discussed in audio/video |
| ▶ Play at Timestamp | Click to jump directly to the relevant moment |
| 🔐 JWT Authentication | Register, login, refresh tokens, logout |
| ⚡ Rate Limiting | Per-user rate limiting via Bucket4j |
| � Local Development | Frontend + backend run locally with MySQL |
| 🔄 CI/CD Pipeline | GitHub Actions: test → build → deploy |

---

## 🏗 Architecture

```
┌─────────────────┐     ┌──────────────────────────┐     ┌──────────┐
│  React Frontend │────▶│  Spring Boot Backend      │────▶│  MySQL   │
│  (Vite + TS)    │     │  (Java 21, Port 8080)     │     │  (8.3)   │
└─────────────────┘     │                           │     └──────────┘
                        │  ┌─────────────────────┐  │
                        │  │  OpenAI API          │  │
                        │  │  · GPT-4 (Chat)      │  │
                        │  │  · Whisper (ASR)     │  │
                        │  └─────────────────────┘  │
                        └──────────────────────────┘
```

**Backend stack:** Spring Boot 3.2 · Java 21 · Spring Security (JWT) · Spring Data JPA · Flyway · Bucket4j  
**Frontend stack:** React 18 · TypeScript · Vite · Zustand · TanStack Query · React Dropzone  
**Infrastructure:** MySQL 8.3 · Local Java backend · Local Vite frontend

---

## 📋 Prerequisites

- **Java 21** (`sdk install java 21-tem`)
- **Maven 3.9+**
- **Node.js 20+** and npm
- **MySQL 8.0+**
- **OpenAI API Key** ([platform.openai.com](https://platform.openai.com))

---

## ⚡ Quick Start (Local)

```bash
# 1. Clone the repository
git clone https://github.com/your-username/docuai.git
cd docuai

# 2. Ensure MySQL is running and create the database
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS docuai; CREATE USER IF NOT EXISTS 'docuai'@'localhost' IDENTIFIED BY 'docuai_pass'; GRANT ALL PRIVILEGES ON docuai.* TO 'docuai'@'localhost'; FLUSH PRIVILEGES;"

# 3. Start the backend
cd backend
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=docuai
export DB_USERNAME=docuai
export DB_PASSWORD=docuai_pass
export OPENAI_API_KEY=sk-your-key-here
export JWT_SECRET=B0tUCTAS85ykP/E+YVNMDcDP+s9sqPW8KTT3YxnHXmo=
mvn spring-boot:run

# 4. Start the frontend in a new terminal
cd ../frontend
npm install
npm run dev
```

Open http://localhost:3002 and the frontend will proxy API requests to http://localhost:8080/api.

---

## 🛠 Local Development Setup

### Backend

```bash
cd backend

# Ensure MySQL is running locally and the database exists.
# Use your preferred MySQL installation and credentials.
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=docuai
export DB_USERNAME=docuai
export DB_PASSWORD=docuai_pass
export OPENAI_API_KEY=sk-your-key-here
export JWT_SECRET=B0tUCTAS85ykP/E+YVNMDcDP+s9sqPW8KTT3YxnHXmo=

mvn spring-boot:run
# Backend starts at http://localhost:8080/api
```

### Frontend

```bash
cd frontend
npm install
npm run dev
# Frontend starts at http://localhost:3002
```

---

## 🧪 Running Tests

### Backend Tests (95%+ coverage enforced by JaCoCo)

```bash
cd backend

# Run all tests
mvn test

# Run tests with coverage report
mvn clean verify

# View coverage report
open target/site/jacoco/index.html
```

### Frontend Tests

```bash
cd frontend

# Run tests
npm test

# Run with coverage
npm run test:coverage
```

---

## 📡 API Documentation

Base URL: `http://localhost:8080/api`

All protected endpoints require: `Authorization: Bearer <access_token>`

### Authentication

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/auth/register` | Register new user | No |
| POST | `/auth/login` | Login, get tokens | No |
| POST | `/auth/refresh` | Refresh access token | No |
| POST | `/auth/logout` | Invalidate tokens | Yes |
| GET  | `/auth/me` | Get current user | Yes |

**Register request:**
```json
{
  "username": "johndoe",
  "email": "john@example.com",
  "password": "securepass123"
}
```

**Login response:**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "uuid-token",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": { "id": 1, "username": "johndoe", "email": "john@example.com", "role": "USER" }
  }
}
```

### Documents

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/documents/upload` | Upload a file (multipart/form-data, field: `file`) |
| GET  | `/documents` | List documents (paginated: `?page=0&size=20`) |
| GET  | `/documents/{id}` | Get document detail with segments |
| GET  | `/documents/{id}/timestamps?topic=...` | Find timestamps for a topic in audio/video |
| GET  | `/documents/{id}/stream` | Stream the raw media file |
| DELETE | `/documents/{id}` | Delete document |

**Supported file types:**
- PDF: `application/pdf`
- Audio: `audio/mpeg`, `audio/wav`, `audio/mp4`, `audio/ogg`, `audio/flac`
- Video: `video/mp4`, `video/avi`, `video/quicktime`, `video/x-matroska`, `video/webm`

**Timestamp response:**
```json
{
  "data": {
    "topic": "machine learning",
    "firstOccurrence": 45.3,
    "segments": [
      { "id": 1, "segmentText": "Machine learning is a subset of AI...", "startTime": 45.3, "endTime": 52.1 }
    ]
  }
}
```

### Chat

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/chat/sessions` | Create session with document IDs |
| GET  | `/chat/sessions` | List user's sessions |
| GET  | `/chat/sessions/{id}` | Get session with full message history |
| POST | `/chat/sessions/{id}/messages` | Send a message, get AI response |
| DELETE | `/chat/sessions/{id}` | Delete session |

**Create session:**
```json
{ "documentIds": [1, 2], "title": "Q4 Analysis" }
```

**Send message:**
```json
{ "content": "What are the main findings in this report?" }
```

**AI response with timestamp:**
```json
{
  "data": {
    "role": "ASSISTANT",
    "content": "The speaker discusses the main findings at [TIMESTAMP: 45.3]...",
    "timestampReference": 45.3,
    "documentId": 2,
    "documentName": "quarterly_review.mp4",
    "tokensUsed": 312
  }
}
```

---

## 🐳 Docker Services

This project now targets local development without Docker. Use a locally running MySQL instance and start the backend and frontend directly.
---

## 🔄 CI/CD Pipeline

The GitHub Actions pipeline (`.github/workflows/ci-cd.yml`) runs on every push:

```
Push to main/develop
         │
         ▼
 ┌───────────────┐    ┌─────────────────┐
 │ Backend Tests │    │ Frontend Tests  │
 │ + JaCoCo 95% │    │ + ESLint + Build│
 └───────┬───────┘    └────────┬────────┘
         └──────────┬──────────┘
                    ▼ (main branch only)
          ┌──────────────────┐
          │  Docker Build    │
          │  Push to GHCR    │
          └────────┬─────────┘
                   ▼
          ┌──────────────────┐
          │ Deploy via SSH   │
          │ (docker compose) │
          └──────────────────┘
```

**Required GitHub Secrets:**
- `OPENAI_API_KEY`
- `JWT_SECRET`
- `DEPLOY_HOST` (production server IP)
- `DEPLOY_USER` (SSH username)
- `DEPLOY_SSH_KEY` (private SSH key)

---

## 📁 Project Structure

```
docuai/
├── .github/
│   └── workflows/ci-cd.yml          # GitHub Actions pipeline
├── backend/
│   ├── src/main/java/com/docuai/
│   │   ├── config/                  # Security, rate limiting
│   │   ├── controller/              # REST controllers
│   │   ├── dto/                     # Request/response DTOs
│   │   ├── exception/               # Error handling
│   │   ├── model/                   # JPA entities
│   │   ├── repository/              # Spring Data repos
│   │   ├── security/                # JWT filter & provider
│   │   └── service/                 # Business logic + OpenAI
│   ├── src/main/resources/
│   │   ├── db/migration/            # Flyway SQL migrations
│   │   └── application.yml          # Configuration
│   ├── src/test/                    # Unit + integration tests
│   ├── Dockerfile                   # Multi-stage JRE build
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── api/client.ts            # Axios + interceptors
│   │   ├── components/              # Reusable components
│   │   ├── pages/                   # Route pages
│   │   ├── store/authStore.ts       # Zustand auth state
│   │   ├── types/index.ts           # TypeScript types
│   │   └── index.css                # Design system
│   ├── Dockerfile                   # Nginx static server
│   ├── nginx.conf                   # SPA routing config
│   └── package.json
├── docker-compose.yml               # Full stack orchestration
├── .env.example                     # Environment template
└── README.md
```

---

## 🔒 Security Notes

- Passwords are hashed with BCrypt (strength 12)
- JWTs expire after 24 hours; refresh tokens after 7 days
- Rate limiting: 20 requests/minute per user on chat and document endpoints
- File type validation on both MIME type and extension
- All file uploads are stored outside the web root
- SQL injection protected by JPA parameterised queries
- CORS configured to allowed origins only

---

## 🙋 Troubleshooting

**Backend fails to start:**
- Check MySQL is running and credentials match `.env`
- Check `OPENAI_API_KEY` is set

**File upload fails:**
- Ensure `FILE_UPLOAD_DIR` is writable by the app user
- Docker: the `upload_data` volume is mounted at `/app/uploads`

**AI responses are slow:**
- GPT-4 and Whisper can take 10–60 seconds for large files — this is normal
- Processing happens asynchronously; poll document status until `READY`

**95% test coverage failure:**
- Run `mvn clean verify` and open `target/site/jacoco/index.html` to see which lines need coverage
