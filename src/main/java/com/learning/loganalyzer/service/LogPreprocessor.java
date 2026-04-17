package com.learning.loganalyzer.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LogPreprocessor {

    @Value("${log-analyzer.max-log-length:12000}")
    private int maxLogLength;

    public String clean(String logText) {
        String cleaned = logText.strip()
                .replaceAll("\\n{3,}", "\n\n");
        if (cleaned.length() > maxLogLength) {
            cleaned = cleaned.substring(0, maxLogLength)
                    + "\n\n[LOG TRUNCATED - exceeded " + maxLogLength + " characters]";
        }
        return cleaned;
    }
}
