package com.docuquery.controller;

import com.docuquery.dto.ChatDTO.*;
import com.docuquery.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Chat Controller - Handles question answering
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    
    private final ChatService chatService;
    
    @PostMapping("/ask")
    public ResponseEntity<AnswerResponse> askQuestion(@RequestBody QuestionRequest request) {
        return ResponseEntity.ok(chatService.askQuestion(request));
    }
    
    @GetMapping("/history/{documentId}")
    public ResponseEntity<List<ChatHistoryItem>> getChatHistory(@PathVariable String documentId) {
        return ResponseEntity.ok(chatService.getChatHistory(documentId));
    }
}
