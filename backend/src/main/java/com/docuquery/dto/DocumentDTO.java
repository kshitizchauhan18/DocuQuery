package com.docuquery.dto;

import com.docuquery.entity.Document;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Document DTOs
 */
public class DocumentDTO {
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DocumentResponse {
        private Long id;
        private String documentId;
        private String filename;
        private Long fileSize;
        private Integer chunksCount;
        private LocalDateTime uploadDate;
        private Document.ProcessingStatus status;
        
        public static DocumentResponse fromEntity(Document doc) {
            return DocumentResponse.builder()
                    .id(doc.getId())
                    .documentId(doc.getDocumentId())
                    .filename(doc.getFilename())
                    .fileSize(doc.getFileSize())
                    .chunksCount(doc.getChunksCount())
                    .uploadDate(doc.getUploadDate())
                    .status(doc.getStatus())
                    .build();
        }
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UploadResponse {
        private Long id;
        private String documentId;
        private String filename;
        private Integer chunksCount;
        private String message;
    }
}
