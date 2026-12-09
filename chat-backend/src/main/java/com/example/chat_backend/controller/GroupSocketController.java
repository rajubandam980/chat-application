package com.example.chat_backend.controller;

import com.example.chat_backend.dto.GroupDto;
import com.example.chat_backend.exception.ApiException;
import com.example.chat_backend.service.GroupService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import java.security.Principal;

@Controller
public class GroupSocketController {

    private final GroupService groups;

    public GroupSocketController(GroupService groups) {
        this.groups = groups;
    }

    // Browser sends to "/app/group.send"
    @MessageMapping("/group.send")
    public void send(@Payload GroupDto.SendRequest req, Principal principal) {
        if (req.groupId() == null) return;
        try {
            groups.sendMessage(req.groupId(), principal.getName(), req.content());
        } catch (ApiException ignored) {
            // Invalid message or not a member: ignored, like one-to-one chat
        }
    }
}