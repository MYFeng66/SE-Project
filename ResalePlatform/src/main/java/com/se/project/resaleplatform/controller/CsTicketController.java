package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.ContentForm;
import com.se.project.resaleplatform.dto.form.RemarkForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.ICsTicketService;
import org.springframework.web.bind.annotation.*;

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
        return ticketService.list(status);
    }

    /** 客服回复工单 */
    @PostMapping("/{id}/reply")
    public Result reply(@PathVariable Long id, @RequestBody ContentForm form) {
        return ticketService.reply(id, form.getContent());
    }

    /** 转派管理员，remark 选填 */
    @PostMapping("/{id}/forward")
    public Result forward(@PathVariable Long id, @RequestBody(required = false) RemarkForm form) {
        return ticketService.forward(id, form == null ? null : form.getRemark());
    }
}
