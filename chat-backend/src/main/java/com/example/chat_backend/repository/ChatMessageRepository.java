package com.example.chat_backend.repository;

import com.example.chat_backend.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    // One-to-one history between two users, oldest first
    @Query("""
            SELECT m FROM ChatMessage m
            WHERE m.groupId IS NULL
              AND ((m.sender = :a AND m.recipient = :b) OR (m.sender = :b AND m.recipient = :a))
            ORDER BY m.sentAt ASC
            """)
    List<ChatMessage> findConversation(@Param("a") String a, @Param("b") String b);

    // My one-to-one messages, newest first (group messages are excluded)
    @Query("""
            SELECT m FROM ChatMessage m
            WHERE m.groupId IS NULL AND (m.sender = :me OR m.recipient = :me)
            ORDER BY m.sentAt DESC
            """)
    List<ChatMessage> findAllForUser(@Param("me") String me);

    // Unread one-to-one messages per sender: rows of [sender, count]
    @Query("""
            SELECT m.sender, COUNT(m) FROM ChatMessage m
            WHERE m.recipient = :me AND m.readAt IS NULL
            GROUP BY m.sender
            """)
    List<Object[]> countUnreadBySender(@Param("me") String me);

    @Modifying
    @Transactional
    @Query("""
            UPDATE ChatMessage m SET m.readAt = :now
            WHERE m.sender = :sender AND m.recipient = :reader AND m.readAt IS NULL
            """)
    int markRead(@Param("sender") String sender, @Param("reader") String reader, @Param("now") Instant now);

    // Group messages
    Optional<ChatMessage> findTopByGroupIdOrderBySentAtDesc(Long groupId);

    List<ChatMessage> findByGroupIdOrderBySentAtAsc(Long groupId);

    @Query("""
            SELECT COUNT(m) FROM ChatMessage m
            WHERE m.groupId = :groupId AND m.sender <> :me AND m.sentAt > :since
            """)
    long countGroupUnread(@Param("groupId") Long groupId, @Param("me") String me, @Param("since") Instant since);
}