package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Ticket;

/** 客服工单（M6） */
public interface ICsTicketService extends IService<Ticket> {

    Result list(String status);

    Result reply(Long id, String content);

    Result forward(Long id, String remark);
}
