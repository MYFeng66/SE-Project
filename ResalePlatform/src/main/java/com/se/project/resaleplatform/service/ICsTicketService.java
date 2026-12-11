package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.entity.Ticket;

import java.util.List;
import java.util.Map;

/** 客服工单（M6） */
public interface ICsTicketService extends IService<Ticket> {

    /** 工单列表，可按状态筛选 */
    List<Map<String, Object>> listTickets(String status);

    /** 客服回复工单，工单转为处理中 */
    void reply(Long id, String content);

    /** 转派管理员，remark 选填 */
    void forward(Long id, String remark);
}
