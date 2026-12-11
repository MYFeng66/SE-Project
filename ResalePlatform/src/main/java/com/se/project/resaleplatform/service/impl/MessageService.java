package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.query.MessageQuery;
import com.se.project.resaleplatform.entity.Conversation;
import com.se.project.resaleplatform.entity.Message;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.ConversationMapper;
import com.se.project.resaleplatform.mapper.MessageMapper;
import com.se.project.resaleplatform.service.IMessageService;
import com.se.project.resaleplatform.service.IUserService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息实现。
 */
@Service
public class MessageService extends ServiceImpl<MessageMapper, Message> implements IMessageService {

    private static final int DEFAULT_MESSAGE_LIMIT = 50;

    private final ConversationMapper conversationMapper;
    private final IUserService userService;

    public MessageService(ConversationMapper conversationMapper, IUserService userService) {
        this.conversationMapper = conversationMapper;
        this.userService = userService;
    }

    @Override
    public List<Map<String, Object>> listConversations() {
        // 当前用户是发送者
        Long senderId = UserHolder.getUserId();
        List<Conversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getUserAId, senderId)
                        .or()
                        .eq(Conversation::getUserBId, senderId));
        // 买卖家同一个会话页面
        for (Conversation conversation : conversations) {
            Long receiverId = senderId.equals(conversation.getUserAId())
                    ? conversation.getUserBId()
                    : conversation.getUserAId();
            fillConversationProfile(conversation, senderId, receiverId);
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (Conversation conversation : conversations) {
            list.add(buildConversationView(conversation));
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> listMessages(Long conversationId, MessageQuery query) {
        int pageSize = query.getSize() == null ? DEFAULT_MESSAGE_LIMIT : query.getSize();
        LambdaQueryWrapper<Message> qw = new LambdaQueryWrapper<>();
        qw.eq(Message::getConversationId, conversationId);

        // 1. 轮询：afterId 有值，直接返回所有 id 比它大的消息
        if (query.getAfterId() != null) {
            qw.gt(Message::getId, query.getAfterId()).orderByAsc(Message::getId);
            return buildMessageViews(list(qw));
        }
        // 2. 首次进入会话界面的消息；上滑查找历史消息
        if (query.getBeforeId() != null) {
            qw.lt(Message::getId, query.getBeforeId());
        }
        qw.orderByDesc(Message::getId).last("limit " + pageSize);
        List<Message> messages = list(qw);
        Collections.reverse(messages);
        return buildMessageViews(messages);
    }

    @Override
    public void sendMessage(Long conversationId, String content) {
        Long senderId = UserHolder.getUserId();
        Conversation conversation = conversationMapper.selectById(conversationId);
        Long receiverId = senderId.equals(conversation.getUserAId())
                ? conversation.getUserBId()
                : conversation.getUserAId();

        Message message = new Message();
        message.setConversationId(conversationId);
        message.setSenderId(senderId);
        message.setContent(content);
        message.setReceiverId(receiverId);
        message.setIsRead(false);
        save(message);
    }

    @Override
    public Map<String, Object> openConversation(Long receiverId) {
        Long senderId = UserHolder.getUserId();
        if (receiverId.equals(senderId)) {
            throw new BusinessException("不能与自己进行对话");
        }

        // 1. 有则复用
        Conversation conversation = byUserPair(senderId, receiverId);
        if (conversation != null) {
            return buildConversationView(conversation);
        }
        // 2. 无则创建
        conversation = new Conversation();
        conversation.setUserAId(senderId);
        conversation.setUserBId(receiverId);
        try {
            conversationMapper.insert(conversation);
        } catch (DuplicateKeyException e) {
            // 3. 并发兜底：连点/重试时另一个请求已插入，直接复用
            Conversation existing = byUserPair(senderId, receiverId);
            return existing == null ? null : buildConversationView(existing);
        }
        return buildConversationView(conversation);
    }

    @Override
    public void markRead(Long conversationId) {
        // 当前用户接收信息
        Long userId = UserHolder.requireUserId();

        LambdaUpdateWrapper<Message> uw = new LambdaUpdateWrapper<>();
        uw.eq(Message::getReceiverId, userId)
                .eq(Message::getConversationId, conversationId)
                .eq(Message::getIsRead, false)
                .set(Message::getIsRead, true);
        update(uw);
    }

    // ==================== 私有方法 ====================

    /** 填充会话的对方资料、最后一条消息与我的未读数。 */
    private void fillConversationProfile(Conversation conversation, Long senderId, Long receiverId) {
        User receiver = userService.getById(receiverId);
        conversation.setReceiverNickname(receiver.getNickname());
        conversation.setReceiverAvatarUrl(receiver.getAvatarUrl());

        // 倒序取最新消息
        Message lastMessage = getOne(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversation.getId())
                        .orderByDesc(Message::getId)
                        .last("limit 1"));
        if (lastMessage != null) {
            conversation.setLastMessage(lastMessage.getContent());
            conversation.setLastTime(lastMessage.getCreateTime());
        }

        // 统计未读消息，当前用户作为 receiver
        long unread = count(new LambdaQueryWrapper<Message>()
                .eq(Message::getReceiverId, senderId)
                .eq(Message::getConversationId, conversation.getId())
                .eq(Message::getIsRead, false));
        conversation.setUnread(unread);
    }

    /** 按无向用户对查询会话（userA/userB 不分先后）。 */
    private Conversation byUserPair(Long userAId, Long userBId) {
        return conversationMapper.selectOne(new LambdaQueryWrapper<Conversation>()
                .and(w -> w.eq(Conversation::getUserAId, userAId)
                        .eq(Conversation::getUserBId, userBId))
                .or(w -> w.eq(Conversation::getUserAId, userBId)
                        .eq(Conversation::getUserBId, userAId)));
    }

    private List<Map<String, Object>> buildMessageViews(List<Message> messages) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Message message : messages) {
            list.add(buildMessageView(message));
        }
        return list;
    }

    private Map<String, Object> buildMessageView(Message message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", message.getId());
        m.put("conversationId", message.getConversationId());
        m.put("senderId", message.getSenderId());
        m.put("receiverId", message.getReceiverId());
        m.put("content", message.getContent());
        m.put("isRead", message.getIsRead());
        m.put("createTime", message.getCreateTime());
        return m;
    }

    private Map<String, Object> buildConversationView(Conversation conversation) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", conversation.getId());
        m.put("userAId", conversation.getUserAId());
        m.put("userBId", conversation.getUserBId());
        m.put("senderNickname", conversation.getSenderNickname());
        m.put("senderAvatarUrl", conversation.getSenderAvatarUrl());
        m.put("receiverNickname", conversation.getReceiverNickname());
        m.put("receiverAvatarUrl", conversation.getReceiverAvatarUrl());
        m.put("unread", conversation.getUnread());
        m.put("lastMessage", conversation.getLastMessage());
        m.put("lastTime", conversation.getLastTime());
        m.put("createTime", conversation.getCreateTime());
        return m;
    }
}
