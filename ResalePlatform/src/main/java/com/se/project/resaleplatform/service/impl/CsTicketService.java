package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Ticket;
import com.se.project.resaleplatform.entity.TicketMessage;
import com.se.project.resaleplatform.mapper.TicketMapper;
import com.se.project.resaleplatform.mapper.TicketMessageMapper;
import com.se.project.resaleplatform.service.ICsTicketService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CsTicketService extends ServiceImpl<TicketMapper, Ticket> implements ICsTicketService {

    private final TicketMessageMapper messageMapper;

    public CsTicketService(TicketMessageMapper messageMapper) {
        this.messageMapper = messageMapper;
    }

    @Override
    public Result list(String status) {
        List<Ticket> tickets = lambdaQuery()
                .eq(StringUtils.hasText(status), Ticket::getStatus, status)
                .orderByAsc(Ticket::getCreateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Ticket t : tickets) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ticketId", t.getId());
            m.put("userId", t.getUserId());
            m.put("title", t.getTitle());
            m.put("source", t.getSource());
            m.put("orderNo", t.getOrderNo());
            m.put("status", t.getStatus());
            m.put("forwardToAdmin", t.getForwardToAdmin());
            m.put("createTime", t.getCreateTime());
            list.add(m);
        }
        return Result.success(list);
    }

    @Override
    public Result reply(Long id, String content) {
        Ticket ticket = getById(id);
        if (ticket == null) {
            return Result.fail("工单不存在");
        }
        if (!StringUtils.hasText(content)) {
            return Result.fail("回复内容不能为空");
        }
        messageMapper.insert(message(ticket.getId(), "CUSTOMER_SERVICE", content));

        ticket.setStatus("PROCESSING");
        ticket.setHandlerId(UserHolder.requireUserId());
        updateById(ticket);
        return Result.success();
    }

    @Override
    public Result forward(Long id, String remark) {
        Ticket ticket = getById(id);
        if (ticket == null) {
            return Result.fail("工单不存在");
        }
        ticket.setForwardToAdmin(true);
        ticket.setForwardRemark(remark);
        ticket.setHandlerId(UserHolder.requireUserId());
        updateById(ticket);
        messageMapper.insert(message(ticket.getId(), "SYSTEM",
                "客服已转派管理员：" + (remark == null ? "" : remark)));
        return Result.success();
    }

    /**
     * 构造一条工单消息（发送人取当前登录用户，未登录按 0 处理）。
     *
     * @param ticketId 工单 id
     * @param role     发送人角色（CUSTOMER_SERVICE / SYSTEM 等）
     * @param content  消息内容
     * @return 待插入的工单消息实体
     */
    private TicketMessage message(Long ticketId, String role, String content) {
        TicketMessage m = new TicketMessage();
        m.setTicketId(ticketId);
        m.setSenderId(UserHolder.getUserId() == null ? 0L : UserHolder.getUserId());
        m.setSenderRole(role);
        m.setContent(content);
        return m;
    }
}
