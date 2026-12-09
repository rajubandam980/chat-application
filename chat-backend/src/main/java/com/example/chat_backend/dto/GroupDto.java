package com.example.chat_backend.dto;

import com.example.chat_backend.entity.GroupRole;
import jakarta.validation.constraints.*;
import java.util.List;

public final class GroupDto {

    private GroupDto() {}

    public record Summary(Long id, String name, String avatarUrl, int memberCount, GroupRole myRole,
                          ChatMessageDto lastMessage, long unreadCount) {}

    public record Member(String username, String displayName, String avatarUrl, GroupRole role) {}

    public record Detail(Long id, String name, String avatarUrl, String createdBy, GroupRole myRole,
                         List<Member> members) {}

    public record CreateRequest(@NotBlank @Size(max = 50) String name,
                                @NotEmpty List<String> members) {}

    public record RenameRequest(@NotBlank @Size(max = 50) String name) {}

    public record AddMembersRequest(@NotEmpty List<String> usernames) {}

    public record RoleRequest(@NotNull GroupRole role) {}

    public record SendRequest(Long groupId, String content) {}
}