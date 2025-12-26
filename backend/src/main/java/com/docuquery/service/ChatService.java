package com.docuquery.service;

import com.docuquery.dto.ChatDTO.*;
import com.docuquery.entity.Chat;
import com.docuquery.entity.Document;
import com.docuquery.entity.User;
import com.docuquery.repository.ChatRepository;
import com.docuquery.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Chat Service - Handles question answering and chat history
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {
    
    private final ChatRepository chatRepository;
    private final UserRepository userRepository;
    private final DocumentService documentService;
    private final AIServiceClient aiServiceClient;
    
    /**
     * Ask a question about a document (or all documents)
     */
    public AnswerResponse askQuestion(QuestionRequest request) {
        try {
            User user = getCurrentUser();
            String documentId = request.getDocumentId();
            Document document = null;
            String conversationContext = "";
            
            // Handle "all" documents mode
            boolean isAllDocs = "all".equalsIgnoreCase(documentId);
            
            if (!isAllDocs) {
                document = documentService.getDocumentByDocumentId(documentId);
                log.info("Querying document: {} with question: {}", document.getDocumentId(), request.getQuestion());
                conversationContext = buildConversationContext(user, document);
            } else {
                log.info("Querying ALL documents with question: {}", request.getQuestion());
                // For all docs mode, no conversation context (fresh each time)
            }
            
            // Query AI service with conversation context
            AIServiceClient.QueryResponse response = aiServiceClient.queryDocument(
                    request.getQuestion(),
                    documentId,  // Pass "all" or specific ID
                    conversationContext
            );
            
            log.info("AI Service response - Answer: {}, Confidence: {}", 
                    response.answer().substring(0, Math.min(50, response.answer().length())), 
                    response.confidence());
            
            // Save chat history (only for single doc mode - skip for "all")
            Long chatId = null;
            LocalDateTime timestamp = LocalDateTime.now();
            
            if (!isAllDocs && document != null) {
                Chat chat = Chat.builder()
                        .user(user)
                        .document(document)
                        .question(request.getQuestion())
                        .answer(response.answer())
                        .confidence(response.confidence())
                        .build();
                
                chat = chatRepository.save(chat);
                chatId = chat.getId();
                timestamp = chat.getTimestamp();
            }
            
            return AnswerResponse.builder()
                    .chatId(chatId)
                    .question(request.getQuestion())
                    .answer(response.answer())
                    .sources(response.sources())
                    .confidence(response.confidence())
                    .timestamp(timestamp)
                    .build();
        } catch (Exception e) {
            log.error("Error in askQuestion: ", e);
            throw e;
        }
    }
    
    /**
     * Build conversation context from recent chat history (last 5 Q&A pairs)
     */
    private String buildConversationContext(User user, Document document) {
        List<Chat> recentChats = chatRepository.findByUserAndDocumentOrderByTimestampAsc(user, document);
        
        if (recentChats.isEmpty()) {
            return "";
        }
        
        // Get last 5 chats for context (avoid too long context)
        int startIdx = Math.max(0, recentChats.size() - 5);
        List<Chat> contextChats = recentChats.subList(startIdx, recentChats.size());
        
        StringBuilder context = new StringBuilder();
        for (Chat chat : contextChats) {
            context.append("Q: ").append(chat.getQuestion()).append("\n");
            context.append("A: ").append(chat.getAnswer()).append("\n\n");
        }
        
        return context.toString();
    }
    
    /**
     * Get chat history for a document
     */
    public List<ChatHistoryItem> getChatHistory(String documentId) {
        User user = getCurrentUser();
        Document document = documentService.getDocumentByDocumentId(documentId);
        
        return chatRepository.findByUserAndDocumentOrderByTimestampAsc(user, document)
                .stream()
                .map(ChatHistoryItem::fromEntity)
                .collect(Collectors.toList());
    }
    
    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}
