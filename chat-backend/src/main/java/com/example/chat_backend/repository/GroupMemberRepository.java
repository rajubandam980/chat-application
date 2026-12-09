package com.example.chat_backend.repository;

import com.example.chat_backend.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {
    List<GroupMember> findByGroupIdOrderByJoinedAtAsc(Long groupId);
    List<GroupMember> findByUsername(String username);
    Optional<GroupMember> findByGroupIdAndUsername(Long groupId, String username);
}