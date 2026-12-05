# Enterprise Knowledge Intelligence — Java RAG Learning Project

A small Spring Boot REST API that accepts text-based PDFs, extracts their text, splits it into chunks, retrieves relevant passages, and asks an LLM to answer using those passages with source references.

## Important implementation note

This is a **beginner learning prototype**. Retrieval currently uses simple keyword-overlap scoring, not vector embeddings or true semantic search. The document index is stored in memory and is cleared when the application restarts. Scanned PDFs need OCR, which is not included. Do not describe these features as implemented unless you add and test them.

## Tech stack

- Java 17
- Spring Boot 3.3.5
- Spring Web / REST
- Apache PDFBox 3
- Groq chat completions API (Llama model)
- Maven

## Requirements

- JDK 17+
- Maven 3.6+
- Groq API key from https://console.groq.com/keys

## Run

Set your API key as an environment variable.

macOS/Linux:
```bash
export GROQ_API_KEY="your_key_here"
mvn spring-boot:run
```

Windows PowerShell:
```powershell
$env:GROQ_API_KEY="your_key_here"
mvn spring-boot:run
```

The server starts at `http://localhost:8080`.

## API endpoints

### 1. Health check
```http
GET /api/health
```

### 2. Upload a PDF
```http
POST /api/documents
Content-Type: multipart/form-data
form field: file = your-pdf-file
```

Example using curl:
```bash
curl -X POST http://localhost:8080/api/documents \
  -F "file=@handbook.pdf"
```

### 3. Ask a question
```http
POST /api/ask
Content-Type: application/json
```

Body:
```json
{
  "question": "What is the leave policy?"
}
```

Example:
```bash
curl -X POST http://localhost:8080/api/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"What is the leave policy?"}'
```

### 4. Clear uploaded document chunks
```http
DELETE /api/documents
```

## How it works

1. `KnowledgeController` exposes the REST endpoints.
2. `KnowledgeService` extracts PDF text using PDFBox.
3. The service divides page text into overlapping chunks.
4. A simple keyword matcher selects up to four relevant chunks.
5. `GroqService` sends the question and retrieved context to the LLM.
6. The response includes an answer and source filename/page references.

## Suggested next improvements

- Replace keyword retrieval with embedding vectors and cosine similarity.
- Store documents and vectors in PostgreSQL with pgvector.
- Add OCR for scanned PDFs.
- Add authentication and per-user document access.
- Add automated tests and persistent storage.

## Responsible use

This repository is a learning implementation. If you publish or adapt it, describe it accurately, understand the code, and do not claim features you have not implemented or tested. Never commit API keys.
