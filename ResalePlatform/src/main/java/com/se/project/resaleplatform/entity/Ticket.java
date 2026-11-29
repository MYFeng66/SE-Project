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
 * 客服工单表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("ticket")
public class Ticket implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 发起人 user.id
     */
    @TableField("user_id")
    private Long userId;

    /**
     * USER/REFUND/SYSTEM
     */
    @TableField("source")
    private String source;

    /**
     * 关联订单号
     */
    @TableField("order_no")
    private String orderNo;

    /**
     * 工单标题
     */
    @TableField("title")
    private String title;

    /**
     * PENDING/PROCESSING/DONE
     */
    @TableField("status")
    private String status;

    /**
     * 受理客服 user.id
     */
    @TableField("handler_id")
    private Long handlerId;

    /**
     * 是否已转派管理员
     */
    @TableField("forward_to_admin")
    private Boolean forwardToAdmin;

    /**
     * 转派说明
     */
    @TableField("forward_remark")
    private String forwardRemark;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;
}
