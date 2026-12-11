package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.MessageForm;
import com.se.project.resaleplatform.dto.query.MessageQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IMessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 消息处理 */
@RestController
@RequestMapping("/messages")
public class MessageController {

    private final IMessageService messageService;

    public MessageController(IMessageService messageService) {
        this.messageService = messageService;
    }

    /** 拉取对话列表 */
    @GetMapping("/conversations")
    public Result list() {
        return Result.success(messageService.listConversations());
    }

    /** 打开（或创建）与指定用户的会话 */
    @PostMapping("/conversations")
    public Result openConversation(@RequestParam("receiverId") Long receiverId) {
        return Result.success(messageService.openConversation(receiverId));
    }

    /** 获取历史消息 */
    @GetMapping("/conversations/{conversationId}/messages")
    public Result listMessages(@PathVariable Long conversationId, MessageQuery query) {
        return Result.success(messageService.listMessages(conversationId, query));
    }

    /** 发送消息 */
    @PostMapping("/conversations/{conversationId}/messages")
    public Result sendMessage(@PathVariable Long conversationId, @RequestBody MessageForm messageForm) {
        messageService.sendMessage(conversationId, messageForm.getContent());
        return Result.success();
    }

    /** 标记会话已读 */
    @PostMapping("/conversations/{conversationId}/read")
    public Result markRead(@PathVariable Long conversationId) {
        messageService.markRead(conversationId);
        return Result.success();
    }
}
