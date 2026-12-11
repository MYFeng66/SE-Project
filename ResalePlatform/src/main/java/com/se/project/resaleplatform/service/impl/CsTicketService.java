package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.entity.Ticket;
import com.se.project.resaleplatform.entity.TicketMessage;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.TicketMapper;
import com.se.project.resaleplatform.mapper.TicketMessageMapper;
import com.se.project.resaleplatform.service.ICsTicketService;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.TicketStatus;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 客服工单实现。
 */
@Service
public class CsTicketService extends ServiceImpl<TicketMapper, Ticket> implements ICsTicketService {

    private final TicketMessageMapper messageMapper;

    public CsTicketService(TicketMessageMapper messageMapper) {
        this.messageMapper = messageMapper;
    }

    @Override
    public List<Map<String, Object>> listTickets(String status) {
        List<Ticket> tickets = lambdaQuery()
                .eq(StringUtils.hasText(status), Ticket::getStatus, status)
                .orderByAsc(Ticket::getCreateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Ticket ticket : tickets) {
            list.add(buildTicketView(ticket));
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reply(Long id, String content) {
        Ticket ticket = requireTicket(id);
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("回复内容不能为空");
        }
        messageMapper.insert(buildTicketMessage(ticket.getId(), Role.CUSTOMER_SERVICE, content));

        ticket.setStatus(TicketStatus.PROCESSING);
        ticket.setHandlerId(UserHolder.requireUserId());
        updateById(ticket);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void forward(Long id, String remark) {
        Ticket ticket = requireTicket(id);
        ticket.setForwardToAdmin(true);
        ticket.setForwardRemark(remark);
        ticket.setHandlerId(UserHolder.requireUserId());
        updateById(ticket);
        messageMapper.insert(buildTicketMessage(ticket.getId(), "SYSTEM",
                "客服已转派管理员：" + (remark == null ? "" : remark)));
    }

    // ==================== 私有方法 ====================

    private Ticket requireTicket(Long id) {
        Ticket ticket = getById(id);
        if (ticket == null) {
            throw new BusinessException("工单不存在");
        }
        return ticket;
    }

    /** 构造一条工单消息（发送人取当前登录用户，未登录按 0 处理）。 */
    private TicketMessage buildTicketMessage(Long ticketId, String role, String content) {
        TicketMessage m = new TicketMessage();
        m.setTicketId(ticketId);
        m.setSenderId(UserHolder.getUserId() == null ? 0L : UserHolder.getUserId());
        m.setSenderRole(role);
        m.setContent(content);
        return m;
    }

    private Map<String, Object> buildTicketView(Ticket ticket) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ticketId", ticket.getId());
        m.put("userId", ticket.getUserId());
        m.put("title", ticket.getTitle());
        m.put("source", ticket.getSource());
        m.put("orderNo", ticket.getOrderNo());
        m.put("status", ticket.getStatus());
        m.put("forwardToAdmin", ticket.getForwardToAdmin());
        m.put("createTime", ticket.getCreateTime());
        return m;
    }
}
