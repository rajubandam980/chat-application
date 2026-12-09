package com.example.chat_backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "group_member",
        uniqueConstraints = @UniqueConstraint(columnNames = {"group_id", "username"}))
public class GroupMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private Long groupId;

    @Column(nullable = false, length = 50)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GroupRole role;

    @Column(nullable = false)
    private Instant joinedAt;

    private Instant lastReadAt; // null = never opened the group

    protected GroupMember() {} // required by JPA

    public GroupMember(Long groupId, String username, GroupRole role, Instant joinedAt) {
        this.groupId = groupId;
        this.username = username;
        this.role = role;
        this.joinedAt = joinedAt;
    }

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public String getUsername() { return username; }
    public GroupRole getRole() { return role; }
    public Instant getJoinedAt() { return joinedAt; }
    public Instant getLastReadAt() { return lastReadAt; }

    public void setRole(GroupRole role) { this.role = role; }
    public void setLastReadAt(Instant lastReadAt) { this.lastReadAt = lastReadAt; }
}