package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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
        Long userId = UserHolder.getUserId();
        List<Conversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getUserId, userId));
        conversations.forEach(conversation -> {
            User seller = userService.getById(conversation.getSellerId());

            //倒序取最新消息
            Message lastMessage = getOne(
                    new LambdaQueryWrapper<Message>()
                            .eq(Message::getConversationId, conversation.getId())
                            .orderByDesc(Message::getId)
                            .last("limit 1"));

            conversation.setSellerNickname(seller.getNickname());
            conversation.setSellerAvatarUrl(seller.getAvatarUrl());

            if (lastMessage != null) {
                conversation.setLastMessage(lastMessage.getContent());
                conversation.setLastTime(lastMessage.getCreateTime());
            }
        });

        return Result.success(conversations);
    }

    @Override
    public Result getMessages(Long conversationId, Long beforeId, Long lastId,  int pageSize) {
        LambdaQueryWrapper<Message> qw = new LambdaQueryWrapper<>();
        qw.eq(Message::getConversationId, conversationId);

        //1. 轮询：lastId 有值：直接返回所有id比ta大的消息
        if (lastId != null){
            qw.gt(Message::getId, lastId).orderByAsc(Message::getId);
            return Result.success(list(qw));
        }
        //2. 首次进入会话界面的消息 上滑查找历史消息
        if (beforeId != null){
            qw.lt(Message::getId, beforeId);
        }
        qw.orderByDesc(Message::getId).last("limit " + pageSize);
        List<Message> messages = list(qw);
        Collections.reverse(messages);
        return Result.success(messages);
    }

    @Override
    public Result sendMessages(Long conversationId, String content) {
        Long userId = UserHolder.getUserId();
        Conversation conversation = conversationMapper.selectById(conversationId);
        Long sellerId = conversation.getSellerId();
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setSenderId(userId);
        message.setContent(content);
        message.setReceiverId(sellerId);
        save(message);
        return Result.success();
    }

    @Override
    public Result openConversation(Long sellerId) {
        Long userId = UserHolder.getUserId();

        if (sellerId.equals(userId)) {
            return Result.fail("不能与自己进行对话");
        }

        //1. 有则复用
        Conversation conversation = conversationMapper.selectOne(
                new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getUserId, userId)
                .eq(Conversation::getSellerId, sellerId));
        if (conversation != null) {
            return Result.success(conversation);
        }
        //2. 无则创建
        conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setSellerId(sellerId);


        try {
            conversationMapper.insert(conversation);
        } catch (DuplicateKeyException e) {
            // 3. 并发兜底：连点/重试时另一个请求已插入，直接复用
            return Result.success(conversationMapper.selectOne(
                    new LambdaQueryWrapper<Conversation>()
                            .eq(Conversation::getUserId, userId)
                            .eq(Conversation::getSellerId, sellerId)
            ));
        }
        return Result.success(conversation);
    }
}
