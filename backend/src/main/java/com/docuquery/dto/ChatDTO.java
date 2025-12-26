package com.docuquery.dto;

import com.docuquery.entity.Chat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Chat DTOs
 */
public class ChatDTO {
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionRequest {
        private String documentId;  // Can be single ID or comma-separated IDs or "all"
        private String question;
        private String conversationContext;  // Previous Q&A for follow-ups
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnswerResponse {
        private Long chatId;
        private String question;
        private String answer;
        private List<String> sources;
        private Double confidence;
        private LocalDateTime timestamp;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatHistoryItem {
        private Long id;
        private String question;
        private String answer;
        private Double confidence;
        private LocalDateTime timestamp;
        
        public static ChatHistoryItem fromEntity(Chat chat) {
            return ChatHistoryItem.builder()
                    .id(chat.getId())
                    .question(chat.getQuestion())
                    .answer(chat.getAnswer())
                    .confidence(chat.getConfidence())
                    .timestamp(chat.getTimestamp())
                    .build();
        }
    }
}
