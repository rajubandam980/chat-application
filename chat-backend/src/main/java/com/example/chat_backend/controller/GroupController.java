package com.example.chat_backend.controller;

import com.example.chat_backend.dto.ChatMessageDto;
import com.example.chat_backend.dto.GroupDto;
import com.example.chat_backend.entity.GroupRole;
import com.example.chat_backend.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groups;

    public GroupController(GroupService groups) {
        this.groups = groups;
    }

    @GetMapping
    public List<GroupDto.Summary> mine(Authentication auth) {
        return groups.myGroups(auth.getName());
    }

    @PostMapping
    public GroupDto.Detail create(@Valid @RequestBody GroupDto.CreateRequest req, Authentication auth) {
        return groups.create(auth.getName(), req.name(), req.members());
    }

    @GetMapping("/{id}")
    public GroupDto.Detail details(@PathVariable Long id, Authentication auth) {
        return groups.details(id, auth.getName());
    }

    @PutMapping("/{id}")
    public GroupDto.Detail rename(@PathVariable Long id, @Valid @RequestBody GroupDto.RenameRequest req,
                                  Authentication auth) {
        return groups.rename(id, auth.getName(), req.name());
    }

    @PostMapping("/{id}/members")
    public GroupDto.Detail addMembers(@PathVariable Long id, @Valid @RequestBody GroupDto.AddMembersRequest req,
                                      Authentication auth) {
        return groups.addMembers(id, auth.getName(), req.usernames());
    }

    @DeleteMapping("/{id}/members/{username}")
    public GroupDto.Detail removeMember(@PathVariable Long id, @PathVariable String username,
                                        Authentication auth) {
        return groups.removeMember(id, auth.getName(), username);
    }

    @PutMapping("/{id}/members/{username}/role")
    public GroupDto.Detail setRole(@PathVariable Long id, @PathVariable String username,
                                   @Valid @RequestBody GroupDto.RoleRequest req, Authentication auth) {
        return groups.setRole(id, auth.getName(), username, req.role());
    }

    @PostMapping("/{id}/leave")
    public Map<String, String> leave(@PathVariable Long id, Authentication auth) {
        groups.leave(id, auth.getName());
        return Map.of("status", "LEFT");
    }

    @GetMapping("/{id}/messages")
    public List<ChatMessageDto> history(@PathVariable Long id, Authentication auth) {
        return groups.history(id, auth.getName());
    }

    @PostMapping("/{id}/read")
    public Map<String, String> read(@PathVariable Long id, Authentication auth) {
        groups.markRead(id, auth.getName());
        return Map.of("status", "OK");
    }
}