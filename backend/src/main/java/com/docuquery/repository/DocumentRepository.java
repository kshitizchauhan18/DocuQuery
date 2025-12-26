package com.docuquery.repository;

import com.docuquery.entity.Document;
import com.docuquery.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Document Repository - Database operations for Document entity
 */
@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    
    List<Document> findByUserOrderByUploadDateDesc(User user);
    
    Optional<Document> findByDocumentId(String documentId);
    
    Optional<Document> findByIdAndUser(Long id, User user);
    
    Optional<Document> findByDocumentIdAndUser(String documentId, User user);
    
    boolean existsByDocumentId(String documentId);
}
