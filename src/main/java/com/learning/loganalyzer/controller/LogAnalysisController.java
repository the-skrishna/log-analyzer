package com.learning.loganalyzer.controller;

import com.learning.loganalyzer.dto.LogAnalysisRequest;
import com.learning.loganalyzer.service.LogPreprocessor;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api")
public class LogAnalysisController {

    private final ChatLanguageModel chatModel;
    private final LogPreprocessor preprocessor;

    public LogAnalysisController(ChatLanguageModel chatModel, LogPreprocessor preprocessor) {
        this.chatModel = chatModel;
        this.preprocessor = preprocessor;
    }

    @PostMapping("/analyze")
    public ResponseEntity<String> analyze(@RequestBody LogAnalysisRequest request) {
        if (request.logText() == null || request.logText().isBlank()) {
            return ResponseEntity.badRequest().body("Log text cannot be empty");
        }
        return ResponseEntity.ok(analyzeLog(request.logText()));
    }

    @PostMapping("/analyze/file")
    public ResponseEntity<String> analyzeFile(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("File cannot be empty");
        }
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        return ResponseEntity.ok(analyzeLog(content));
    }

    private String analyzeLog(String logText) {
        String cleaned = preprocessor.clean(logText);
        String prompt = """
                You are a senior log analyst. Analyze the following log entry and provide:
                1. Summary: Brief overview of what happened
                2. Root Cause: What caused this issue
                3. Severity: CRITICAL, HIGH, MEDIUM, or LOW
                4. Impact: What systems or users are affected
                5. Suggested Fix: Actionable steps to resolve

                Log Entry:
                %s
                """.formatted(cleaned);
        return chatModel.generate(prompt);
    }
}
