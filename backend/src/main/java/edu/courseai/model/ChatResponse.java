package edu.courseai.model;

public record ChatResponse(
        String content,
        int promptTokens,
        int completionTokens,
        int totalTokens,
        long durationMs
) {
}
