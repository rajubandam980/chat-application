package com.example.chat_backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "messages", indexes = @Index(columnList = "sender, recipient"))
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String sender;

    @Column(length = 50) // null for group messages
    private String recipient;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(nullable = false)
    private Instant sentAt;

    private Instant readAt; // null = not read yet

    @Column(name = "group_id") // null for one-to-one messages
    private Long groupId;

    @Column(name = "system_message", nullable = false)
    private boolean systemMessage;

    protected ChatMessage() {} // required by JPA

    public ChatMessage(String sender, String recipient, String content, Instant sentAt) {
        this.sender = sender;
        this.recipient = recipient;
        this.content = content;
        this.sentAt = sentAt;
    }

    public static ChatMessage inGroup(Long groupId, String sender, String content, Instant sentAt, boolean system) {
        ChatMessage m = new ChatMessage(sender, null, content, sentAt);
        m.groupId = groupId;
        m.systemMessage = system;
        return m;
    }

    public Long getId() { return id; }
    public String getSender() { return sender; }
    public String getRecipient() { return recipient; }
    public String getContent() { return content; }
    public Instant getSentAt() { return sentAt; }
    public Instant getReadAt() { return readAt; }
    public Long getGroupId() { return groupId; }
    public boolean isSystemMessage() { return systemMessage; }
}