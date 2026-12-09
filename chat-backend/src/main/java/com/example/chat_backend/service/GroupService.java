package com.example.chat_backend.service;

import com.example.chat_backend.dto.ChatMessageDto;
import com.example.chat_backend.dto.GroupDto;
import com.example.chat_backend.entity.ChatGroup;
import com.example.chat_backend.entity.ChatMessage;
import com.example.chat_backend.entity.GroupMember;
import com.example.chat_backend.entity.GroupRole;
import com.example.chat_backend.exception.ApiException;
import com.example.chat_backend.repository.ChatGroupRepository;
import com.example.chat_backend.repository.ChatMessageRepository;
import com.example.chat_backend.repository.GroupMemberRepository;
import com.example.chat_backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class GroupService {

    private final ChatGroupRepository groups;
    private final GroupMemberRepository members;
    private final ChatMessageRepository messages;
    private final UserRepository users;
    private final SimpMessagingTemplate ws;

    public GroupService(ChatGroupRepository groups, GroupMemberRepository members,
                        ChatMessageRepository messages, UserRepository users,
                        SimpMessagingTemplate ws) {
        this.groups = groups;
        this.members = members;
        this.messages = messages;
        this.users = users;
        this.ws = ws;
    }

    // ---------- Reading ----------

    @Transactional(readOnly = true)
    public List<GroupDto.Summary> myGroups(String me) {
        List<GroupDto.Summary> result = new ArrayList<>();
        for (GroupMember mine : members.findByUsername(me)) {
            Optional<ChatGroup> group = groups.findById(mine.getGroupId());
            if (group.isEmpty()) continue;

            Long groupId = mine.getGroupId();
            Instant since = mine.getLastReadAt() != null ? mine.getLastReadAt() : mine.getJoinedAt();
            ChatMessage last = messages.findTopByGroupIdOrderBySentAtDesc(groupId).orElse(null);

            result.add(new GroupDto.Summary(
                    groupId,
                    group.get().getName(),
                    group.get().getAvatarUrl(),
                    members.findByGroupIdOrderByJoinedAtAsc(groupId).size(),
                    mine.getRole(),
                    last == null ? null : ChatMessageDto.from(last),
                    messages.countGroupUnread(groupId, me, since)));
        }
        // Most recent activity first
        result.sort(Comparator.comparing(
                        (GroupDto.Summary s) -> s.lastMessage() == null ? Instant.EPOCH : s.lastMessage().sentAt())
                .reversed());
        return result;
    }

    @Transactional(readOnly = true)
    public GroupDto.Detail details(Long groupId, String me) {
        GroupMember mine = requireMember(groupId, me);
        ChatGroup g = requireGroup(groupId);
        return new GroupDto.Detail(g.getId(), g.getName(), g.getAvatarUrl(), g.getCreatedBy(),
                mine.getRole(), memberList(groupId));
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> history(Long groupId, String me) {
        requireMember(groupId, me);
        return messages.findByGroupIdOrderBySentAtAsc(groupId).stream()
                .map(ChatMessageDto::from)
                .toList();
    }

    // ---------- Creating and changing groups ----------

    @Transactional
    public GroupDto.Detail create(String me, String name, List<String> memberNames) {
        String groupName = cleanName(name);

        Set<String> invited = new LinkedHashSet<>();
        for (String raw : memberNames) {
            String candidate = raw == null ? "" : raw.trim();
            if (candidate.isEmpty() || candidate.equals(me)) continue;
            if (!users.existsByUsername(candidate)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "No user named " + candidate + ".");
            }
            invited.add(candidate);
        }
        if (invited.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add at least one other person.");
        }

        Instant now = Instant.now();
        ChatGroup g = groups.save(new ChatGroup(groupName, me, now));
        members.save(new GroupMember(g.getId(), me, GroupRole.ADMIN, now));
        for (String u : invited) {
            members.save(new GroupMember(g.getId(), u, GroupRole.MEMBER, now));
        }

        announce(g.getId(), me, me + " created the group");
        return details(g.getId(), me);
    }

    @Transactional
    public GroupDto.Detail rename(Long groupId, String me, String name) {
        requireAdmin(groupId, me);
        ChatGroup g = requireGroup(groupId);
        String newName = cleanName(name);
        g.setName(newName);
        groups.save(g);

        announce(groupId, me, me + " changed the group name to \"" + newName + "\"");
        return details(groupId, me);
    }

    @Transactional
    public GroupDto.Detail addMembers(Long groupId, String me, List<String> usernames) {
        requireAdmin(groupId, me);
        requireGroup(groupId);

        Instant now = Instant.now();
        List<String> added = new ArrayList<>();
        for (String raw : usernames) {
            String candidate = raw == null ? "" : raw.trim();
            if (candidate.isEmpty()) continue;
            if (members.findByGroupIdAndUsername(groupId, candidate).isPresent()) continue;
            if (!users.existsByUsername(candidate)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "No user named " + candidate + ".");
            }
            members.save(new GroupMember(groupId, candidate, GroupRole.MEMBER, now));
            added.add(candidate);
        }
        if (added.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Those people are already in the group.");
        }

        announce(groupId, me, me + " added " + String.join(", ", added));
        return details(groupId, me);
    }

    @Transactional
    public GroupDto.Detail removeMember(Long groupId, String me, String target) {
        if (target.equals(me)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use leave to exit the group.");
        }
        requireAdmin(groupId, me);
        GroupMember t = targetMember(groupId, target);

        // Announce first so the removed person also receives the notice
        announce(groupId, me, me + " removed " + target);
        members.delete(t);
        return details(groupId, me);
    }

    @Transactional
    public void leave(Long groupId, String me) {
        GroupMember mine = requireMember(groupId, me);
        announce(groupId, me, me + " left");
        members.delete(mine);

        // Keep at least one admin: promote the longest-standing member
        List<GroupMember> remaining = members.findByGroupIdOrderByJoinedAtAsc(groupId);
        if (!remaining.isEmpty() && remaining.stream().noneMatch(m -> m.getRole() == GroupRole.ADMIN)) {
            GroupMember next = remaining.get(0);
            next.setRole(GroupRole.ADMIN);
            members.save(next);
            announce(groupId, next.getUsername(), next.getUsername() + " is now an admin");
        }
    }

    @Transactional
    public GroupDto.Detail setRole(Long groupId, String me, String target, GroupRole role) {
        requireAdmin(groupId, me);
        GroupMember t = targetMember(groupId, target);
        if (t.getRole() == role) return details(groupId, me);

        if (role == GroupRole.MEMBER) {
            long admins = members.findByGroupIdOrderByJoinedAtAsc(groupId).stream()
                    .filter(m -> m.getRole() == GroupRole.ADMIN)
                    .count();
            if (admins <= 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "A group needs at least one admin.");
            }
        }

        t.setRole(role);
        members.save(t);
        announce(groupId, me, role == GroupRole.ADMIN
                ? me + " made " + target + " an admin"
                : me + " removed " + target + " as admin");
        return details(groupId, me);
    }

    @Transactional
    public void markRead(Long groupId, String me) {
        GroupMember mine = requireMember(groupId, me);
        mine.setLastReadAt(Instant.now());
        members.save(mine);
    }

    // ---------- Sending ----------

    @Transactional
    public ChatMessageDto sendMessage(Long groupId, String me, String text) {
        requireMember(groupId, me);
        String content = cleanText(text);

        ChatMessage saved = messages.save(ChatMessage.inGroup(groupId, me, content, Instant.now(), false));
        ChatMessageDto dto = ChatMessageDto.from(saved);
        notifyMembers(groupId, dto);
        return dto;
    }

    // ---------- Helpers ----------

    private void announce(Long groupId, String actor, String text) {
        ChatMessage m = messages.save(ChatMessage.inGroup(groupId, actor, text, Instant.now(), true));
        notifyMembers(groupId, ChatMessageDto.from(m));
    }

    private void notifyMembers(Long groupId, ChatMessageDto dto) {
        for (GroupMember m : members.findByGroupIdOrderByJoinedAtAsc(groupId)) {
            ws.convertAndSendToUser(m.getUsername(), "/queue/messages", dto);
        }
    }

    private List<GroupDto.Member> memberList(Long groupId) {
        return members.findByGroupIdOrderByJoinedAtAsc(groupId).stream()
                .map(m -> {
                    var user = users.findByUsername(m.getUsername()).orElse(null);
                    return new GroupDto.Member(
                            m.getUsername(),
                            user == null ? null : user.getDisplayName(),
                            user == null ? null : user.getAvatarUrl(),
                            m.getRole());
                })
                .toList();
    }

    private GroupMember requireMember(Long groupId, String username) {
        return members.findByGroupIdAndUsername(groupId, username)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "You are not in this group."));
    }

    private GroupMember targetMember(Long groupId, String username) {
        return members.findByGroupIdAndUsername(groupId, username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, username + " is not in this group."));
    }

    private void requireAdmin(Long groupId, String username) {
        if (requireMember(groupId, username).getRole() != GroupRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only group admins can do that.");
        }
    }

    private ChatGroup requireGroup(Long groupId) {
        return groups.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Group not found."));
    }

    private static String cleanName(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty() || s.length() > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Group name must be 1 to 50 characters.");
        }
        return s;
    }

    private static String cleanText(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty() || s.length() > 2000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message must be 1 to 2000 characters.");
        }
        return s;
    }
}