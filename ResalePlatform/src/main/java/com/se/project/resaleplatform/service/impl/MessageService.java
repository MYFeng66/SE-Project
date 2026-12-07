package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Conversation;
import com.se.project.resaleplatform.entity.Message;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.mapper.ConversationMapper;
import com.se.project.resaleplatform.mapper.MessageMapper;
import com.se.project.resaleplatform.service.IMessageService;
import com.se.project.resaleplatform.service.IProductService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class MessageService extends ServiceImpl<MessageMapper, Message> implements IMessageService {

    private final ConversationMapper conversationMapper;

    private final IProductService productService;

    public MessageService(ConversationMapper conversationMapper,
                          IProductService productService) {
        this.conversationMapper = conversationMapper;
        this.productService = productService;
    }

    @Override
    public Result getConversations() {
        Long userId = UserHolder.getUserId();
        List<Conversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getUserId, userId));
        return Result.success(conversations);
    }

    @Override
    public Result getMessages(Long conversationId, int page, int pageSize) {
        List<Message> messages = list(new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .orderByAsc(Message::getCreateTime)
                .last("limit " + page * pageSize + "," + pageSize));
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
