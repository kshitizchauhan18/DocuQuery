package com.docuquery.repository;

import com.docuquery.entity.Chat;
import com.docuquery.entity.Document;
import com.docuquery.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Chat Repository - Database operations for Chat entity
 */
@Repository
public interface ChatRepository extends JpaRepository<Chat, Long> {
    
    List<Chat> findByDocumentOrderByTimestampAsc(Document document);
    
    List<Chat> findByUserOrderByTimestampDesc(User user);
    
    List<Chat> findByUserAndDocumentOrderByTimestampAsc(User user, Document document);
    
    void deleteByDocument(Document document);
}
