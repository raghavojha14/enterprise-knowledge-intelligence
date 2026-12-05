package com.example.knowledge;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class KnowledgeController {
    private final KnowledgeService knowledgeService;
    private final GroqService groqService;

    public KnowledgeController(KnowledgeService knowledgeService, GroqService groqService) {
        this.knowledgeService = knowledgeService;
        this.groqService = groqService;
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) {
        try {
            int count = knowledgeService.ingest(file);
            return ResponseEntity.ok(Map.of(
                    "message", "PDF processed successfully",
                    "filename", file.getOriginalFilename(),
                    "chunksAdded", count,
                    "totalChunks", knowledgeService.getChunkCount()
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/ask")
    public ResponseEntity<?> ask(@RequestBody AskRequest request) {
        if (request.question() == null || request.question().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Question cannot be empty."));
        }
        List<DocumentChunk> sources = knowledgeService.retrieve(request.question(), 4);
        if (sources.isEmpty()) {
            return ResponseEntity.ok(Map.of("answer",
                    "I could not find relevant information. Upload a text-based PDF or try another question.",
                    "sources", List.of()));
        }
        try {
            String answer = groqService.generateAnswer(request.question(), sources);
            List<Map<String, Object>> citations = sources.stream()
                    .map(chunk -> Map.<String, Object>of(
                            "filename", chunk.filename(),
                            "page", chunk.pageNumber(),
                            "text", chunk.text()))
                    .toList();
            return ResponseEntity.ok(Map.of("answer", answer, "sources", citations));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "storedChunks", knowledgeService.getChunkCount());
    }

    @DeleteMapping("/documents")
    public Map<String, String> clearDocuments() {
        knowledgeService.clear();
        return Map.of("message", "In-memory document index cleared.");
    }

    public record AskRequest(String question) {}
}
