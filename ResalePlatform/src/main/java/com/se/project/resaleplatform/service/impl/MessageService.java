package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.query.MessageQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Conversation;
import com.se.project.resaleplatform.entity.Message;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.mapper.ConversationMapper;
import com.se.project.resaleplatform.mapper.MessageMapper;
import com.se.project.resaleplatform.service.IMessageService;
import com.se.project.resaleplatform.service.IProductService;
import com.se.project.resaleplatform.service.IUserService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


@Service
public class MessageService extends ServiceImpl<MessageMapper, Message> implements IMessageService {

    private final ConversationMapper conversationMapper;

    private final IProductService productService;

    private final IUserService userService;

    public MessageService(ConversationMapper conversationMapper,
                          IProductService productService, IUserService userService) {
        this.conversationMapper = conversationMapper;
        this.productService = productService;
        this.userService = userService;
    }

    @Override
    public Result getConversations() {
        //当前用户是发送者
        Long senderId = UserHolder.getUserId();
        List<Conversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getUserAId, senderId)
                        .or()
                        .eq(Conversation::getUserBId, senderId));
        //买卖家同一个会话页面
        conversations.forEach(conversation -> {
            Long receiverId = (senderId.equals(conversation.getUserAId()))?
                    conversation.getUserBId():conversation.getUserAId();
            getConversationProfile(conversation, senderId, receiverId);
        });
        return Result.success(conversations);
    }

    private void getConversationProfile(Conversation conversation, Long senderId, Long receiverId){
        User receiver = userService.getById(receiverId);
        conversation.setReceiverNickname(receiver.getNickname());
        conversation.setReceiverAvatarUrl(receiver.getAvatarUrl());

        //倒序取最新消息
        Message lastMessage = getOne(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversation.getId())
                        .orderByDesc(Message::getId)
                        .last("limit 1"));

        //没有发过信息
        if (lastMessage != null) {
            conversation.setLastMessage(lastMessage.getContent());
            conversation.setLastTime(lastMessage.getCreateTime());
        }

        //统计未读消息，当前用户作为 receiver
        long unread = count(new LambdaQueryWrapper<Message>()
                .eq(Message::getReceiverId, senderId)
                .eq(Message::getConversationId, conversation.getId())
                .eq(Message::getIsRead, false));
        conversation.setUnread(unread);
    }

    @Override
    public Result getMessages(Long conversationId, MessageQuery query) {
        int pageSize = query.getSize() == null ? 50 : query.getSize();
        LambdaQueryWrapper<Message> qw = new LambdaQueryWrapper<>();
        qw.eq(Message::getConversationId, conversationId);

        //1. 轮询：afterId 有值：直接返回所有id比ta大的消息
        if (query.getAfterId() != null){
            qw.gt(Message::getId, query.getAfterId()).orderByAsc(Message::getId);
            return Result.success(list(qw));
        }
        //2. 首次进入会话界面的消息 上滑查找历史消息
        if (query.getBeforeId() != null){
            qw.lt(Message::getId, query.getBeforeId());
        }
        qw.orderByDesc(Message::getId).last("limit " + pageSize);
        List<Message> messages = list(qw);
        Collections.reverse(messages);
        return Result.success(messages);
    }

    @Override
    public Result sendMessages(Long conversationId, String content) {
        Long senderId = UserHolder.getUserId();
        Conversation conversation = conversationMapper.selectById(conversationId);
        Long receiverId = (senderId.equals(conversation.getUserAId()))?
                conversation.getUserBId():conversation.getUserAId();
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setSenderId(senderId);
        message.setContent(content);
        message.setReceiverId(receiverId);
        message.setIsRead(false);
        save(message);
        return Result.success();
    }

    @Override
    public Result openConversation(Long receiverId) {
        Long senderId = UserHolder.getUserId();

        if (receiverId.equals(senderId)) {
            return Result.fail("不能与自己进行对话");
        }

        //1. 有则复用
        Conversation conversation = conversationMapper.selectOne(
                new LambdaQueryWrapper<Conversation>()
                        .and(w ->
                                w.eq(Conversation::getUserAId, senderId)
                                .eq(Conversation::getUserBId, receiverId))
                        .or(w ->
                                w.eq(Conversation::getUserAId, receiverId)
                                .eq(Conversation::getUserBId, senderId)));
        if (conversation != null) {
            return Result.success(conversation);
        }
        //2. 无则创建
        conversation = new Conversation();
        conversation.setUserAId(senderId);
        conversation.setUserBId(receiverId);


        try {
            conversationMapper.insert(conversation);
        } catch (DuplicateKeyException e) {
            // 3. 并发兜底：连点/重试时另一个请求已插入，直接复用
            return Result.success(conversationMapper.selectOne(
                    new LambdaQueryWrapper<Conversation>()
                            .and(w ->
                                    w.eq(Conversation::getUserAId, senderId)
                                            .eq(Conversation::getUserBId, receiverId))
                            .or(w ->
                                    w.eq(Conversation::getUserAId, receiverId)
                                            .eq(Conversation::getUserBId, senderId)))
            );
        }
        return Result.success(conversation);
    }

    @Override
    public Result markRead(Long conversationId) {
        //当前用户接收信息
        Long userId = UserHolder.requireUserId();

        LambdaUpdateWrapper<Message> qw = new LambdaUpdateWrapper<>();
        qw.eq(Message::getReceiverId, userId)
                .eq(Message::getConversationId, conversationId)
                .eq(Message::getIsRead, false)
                .set(Message::getIsRead, true);
        update(qw);
        return Result.success();
    }
}
