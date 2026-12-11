package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.ContentForm;
import com.se.project.resaleplatform.dto.form.RemarkForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.ICsTicketService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 客服工作台（M6）：工单处理 */
@RestController
@RequestMapping("/cs/tickets")
public class CsTicketController {

    private final ICsTicketService ticketService;

    public CsTicketController(ICsTicketService ticketService) {
        this.ticketService = ticketService;
    }

    /** 工单列表，可按状态筛选 */
    @GetMapping
    public Result list(@RequestParam(required = false) String status) {
        return Result.success(ticketService.listTickets(status));
    }

    /** 客服回复工单 */
    @PostMapping("/{id}/reply")
    public Result reply(@PathVariable Long id, @RequestBody ContentForm form) {
        ticketService.reply(id, form.getContent());
        return Result.success();
    }

    /** 转派管理员，remark 选填 */
    @PostMapping("/{id}/forward")
    public Result forward(@PathVariable Long id, @RequestBody(required = false) RemarkForm form) {
        ticketService.forward(id, form == null ? null : form.getRemark());
        return Result.success();
    }
}
