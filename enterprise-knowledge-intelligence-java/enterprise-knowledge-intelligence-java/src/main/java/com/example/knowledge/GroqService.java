package com.example.knowledge;

import java.net.http.*;
import java.net.URI;
import java.time.Duration;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GroqService {
    @Value("${groq.api-key:}")
    private String apiKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public String generateAnswer(String question, List<DocumentChunk> sources) throws Exception {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GROQ_API_KEY is not configured.");
        }

        StringBuilder context = new StringBuilder();
        for (DocumentChunk chunk : sources) {
            context.append("[Source: ").append(chunk.filename())
                    .append(", page ").append(chunk.pageNumber()).append("]\n")
                    .append(chunk.text()).append("\n\n");
        }

        var messages = mapper.createArrayNode();
        messages.addObject()
                .put("role", "system")
                .put("content", "Answer only from the supplied document excerpts. If the answer is absent, say you could not find it in the uploaded documents. Cite sources as [filename, page N]. Do not invent facts.");
        messages.addObject()
                .put("role", "user")
                .put("content", "DOCUMENT EXCERPTS:\n" + context + "\nQUESTION:\n" + question);

        var body = mapper.createObjectNode();
        body.put("model", "llama-3.3-70b-versatile");
        body.set("messages", messages);
        body.put("temperature", 0.2);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("LLM API returned HTTP " + response.statusCode() + ": " + response.body());
        }
        JsonNode json = mapper.readTree(response.body());
        return json.path("choices").path(0).path("message").path("content").asText();
    }
}
