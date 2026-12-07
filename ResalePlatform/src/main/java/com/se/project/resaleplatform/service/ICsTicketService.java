package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Ticket;

/** 客服工单（M6） */
public interface ICsTicketService extends IService<Ticket> {

    /** 工单列表，可按状态筛选 */
    Result list(String status);

    /** 客服回复工单，工单转为处理中 */
    Result reply(Long id, String content);

    /** 转派管理员，remark 选填 */
    Result forward(Long id, String remark);
}
