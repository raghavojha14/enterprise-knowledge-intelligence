package com.example.knowledge;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KnowledgeService {
    private final List<DocumentChunk> chunks = new CopyOnWriteArrayList<>();

    public int ingest(MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getOriginalFilename() == null ||
                !file.getOriginalFilename().toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Please upload a non-empty PDF file.");
        }

        List<DocumentChunk> extracted = new ArrayList<>();
        try (var document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = stripper.getText(document).replaceAll("\\s+", " ").trim();
                if (!text.isBlank()) {
                    extracted.addAll(splitIntoChunks(text, file.getOriginalFilename(), page));
                }
            }
        }

        if (extracted.isEmpty()) {
            throw new IllegalArgumentException("No selectable text found. Scanned PDFs need OCR.");
        }
        chunks.addAll(extracted);
        return extracted.size();
    }

    private List<DocumentChunk> splitIntoChunks(String text, String filename, int page) {
        int chunkSize = 700;
        int overlap = 100;
        List<DocumentChunk> result = new ArrayList<>();
        for (int start = 0; start < text.length(); start += chunkSize - overlap) {
            int end = Math.min(start + chunkSize, text.length());
            String part = text.substring(start, end).trim();
            if (!part.isBlank()) result.add(new DocumentChunk(part, filename, page));
            if (end == text.length()) break;
        }
        return result;
    }

    public List<DocumentChunk> retrieve(String question, int limit) {
        Set<String> queryTerms = tokenize(question);
        if (queryTerms.isEmpty()) return List.of();

        return chunks.stream()
                .map(chunk -> Map.entry(chunk, score(chunk.text(), queryTerms)))
                .filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.<DocumentChunk, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private int score(String text, Set<String> queryTerms) {
        Set<String> terms = tokenize(text);
        int score = 0;
        for (String term : queryTerms) if (terms.contains(term)) score++;
        return score;
    }

    private Set<String> tokenize(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(token -> token.length() > 2)
                .collect(Collectors.toSet());
    }

    public int getChunkCount() { return chunks.size(); }
    public void clear() { chunks.clear(); }
}
