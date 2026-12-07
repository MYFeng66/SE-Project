package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.MessageDTO;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IMessageService;
import org.springframework.web.bind.annotation.*;

/** 消息处理 */

@RestController
@RequestMapping("/messages")
public class MessageController {


    private final IMessageService messageService;

    public MessageController(IMessageService messageService) {
        this.messageService = messageService;
    }

    /** 拉取对话列表*/
    @GetMapping("/conversations")
    public Result getConversations() {
        return messageService.getConversations();
    }

    @PostMapping("/conversations")
    public Result openConversation(@RequestParam("receiverId") Long receiverId) {
        return messageService.openConversation(receiverId);
    }

    /** 获取历史消息 */
    @GetMapping("/conversations/{conversationId}/messages")
    public Result getMessages(@PathVariable Long conversationId,
                              @RequestParam(required = false) Long afterId,
                              @RequestParam(required = false) Long beforeId,
                              @RequestParam(defaultValue = "50") int size) {
        return messageService.getMessages(conversationId, beforeId, afterId, size);
    }

    /** 发送消息 */
    @PostMapping("/conversations/{conversationId}/messages")
    public Result sendMessages(@PathVariable Long conversationId, @RequestBody MessageDTO messageDTO) {
        return messageService.sendMessages(conversationId, messageDTO.getContent());
    }

    @PostMapping("/conversations/{conversationId}/read")
    public Result markRead(@PathVariable Long conversationId) {
        return messageService.markRead(conversationId);
    }
}
