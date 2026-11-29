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
 * 退款申请表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("refund_request")
public class RefundRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 订单 id
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 申请人 user.id
     */
    @TableField("buyer_id")
    private Long buyerId;

    /**
     * 退款理由
     */
    @TableField("reason")
    private String reason;

    /**
     * SELLER/SERVICE/ADMIN
     */
    @TableField("stage")
    private String stage;

    /**
     * NULL 未处理，1 同意，0 拒绝
     */
    @TableField("seller_agree")
    private Boolean sellerAgree;

    /**
     * 处理人 user.id
     */
    @TableField("handler_id")
    private Long handlerId;

    /**
     * 处理结论
     */
    @TableField("handle_result")
    private String handleResult;

    /**
     * 转客服后生成的工单 id
     */
    @TableField("ticket_id")
    private Long ticketId;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 处理时间
     */
    @TableField("handle_time")
    private LocalDateTime handleTime;
}
