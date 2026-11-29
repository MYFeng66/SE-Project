package com.se.project.resaleplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 工单对话消息表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("ticket_message")
public class TicketMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属工单 id
     */
    @TableField("ticket_id")
    private Long ticketId;

    /**
     * 发送人 user.id
     */
    @TableField("sender_id")
    private Long senderId;

    /**
     * USER/CUSTOMER_SERVICE/ADMIN/SYSTEM
     */
    @TableField("sender_role")
    private String senderRole;

    /**
     * 消息内容
     */
    @TableField("content")
    private String content;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
