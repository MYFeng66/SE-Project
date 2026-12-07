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
    public Result openConversation(@RequestParam("sellerId") Long sellerId) {
        return messageService.openConversation(sellerId);
    }

    /** 获取历史消息 */
    @GetMapping("/conversations/{conversationId}/messages")
    public Result getMessages(@PathVariable Long conversationId,
                             @RequestParam ("page") int page,
                             @RequestParam ("size") int pageSize) {
        return messageService.getMessages(conversationId, page, pageSize);
    }

    /** 发送消息 */
    @PostMapping("/conversations/{conversationId}/messages")
    public Result sendMessages(@PathVariable Long conversationId, @RequestBody MessageDTO messageDTO) {
        return messageService.sendMessages(conversationId, messageDTO.getContent());
    }
}
