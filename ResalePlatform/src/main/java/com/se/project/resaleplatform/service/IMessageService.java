package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.query.MessageQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Message;

/** 消息：买家-卖家私聊与用户-客服会话 */
public interface IMessageService extends IService<Message> {

    /** 会话列表（卖家私聊 + 客服会话），客服会话置顶 */
    Result getConversations();

    /** 分页拉取会话历史消息（游标：afterId 轮询新消息，beforeId 上滑翻旧消息） */
    Result getMessages(Long conversationId, MessageQuery query);

    /** 发送消息 */
    Result sendMessages(Long conservationId, String content);

    Result openConversation(Long receiverId);

    Result markRead(Long conversationId);
}
