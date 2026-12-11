package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.query.MessageQuery;
import com.se.project.resaleplatform.entity.Message;

import java.util.List;
import java.util.Map;

/** 消息：买家-卖家私聊与用户-客服会话 */
public interface IMessageService extends IService<Message> {

    /** 会话列表（卖家私聊 + 客服会话），客服会话置顶 */
    List<Map<String, Object>> listConversations();

    /** 分页拉取会话历史消息（游标：afterId 轮询新消息，beforeId 上滑翻旧消息） */
    List<Map<String, Object>> listMessages(Long conversationId, MessageQuery query);

    /** 发送消息 */
    void sendMessage(Long conversationId, String content);

    /** 打开（或创建）与指定用户的会话 */
    Map<String, Object> openConversation(Long receiverId);

    /** 将会话中我接收的消息标记为已读 */
    void markRead(Long conversationId);
}
