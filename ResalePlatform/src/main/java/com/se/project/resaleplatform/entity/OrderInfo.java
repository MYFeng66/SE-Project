package com.se.project.resaleplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 订单表（uk_buyer_request 承担支付幂等）
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("order_info")
public class OrderInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 业务单号
     */
    @TableField("order_no")
    private String orderNo;

    /**
     * 买家 user.id
     */
    @TableField("buyer_id")
    private Long buyerId;

    /**
     * 卖家 user.id
     */
    @TableField("seller_id")
    private Long sellerId;

    /**
     * 商品 id
     */
    @TableField("product_id")
    private Long productId;

    /**
     * 下单时标题快照
     */
    @TableField("title_snapshot")
    private String titleSnapshot;

    /**
     * 下单时首图快照
     */
    @TableField("cover_url")
    private String coverUrl;

    /**
     * 订单总额
     */
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
     * UNPAID/PAID/SHIPPED/FINISHED/TO_REVIEW/REVIEWED/CANCELLED/REFUNDING/REFUNDED
     */
    @TableField("status")
    private String status;

    /**
     * 收货人
     */
    @TableField("receiver_name")
    private String receiverName;

    /**
     * 收货电话
     */
    @TableField("receiver_phone")
    private String receiverPhone;

    /**
     * 收货地址
     */
    @TableField("receiver_address")
    private String receiverAddress;

    /**
     * 支付幂等 ID
     */
    @TableField("request_id")
    private String requestId;

    /**
     * 支付时间
     */
    @TableField("pay_time")
    private LocalDateTime payTime;

    /**
     * 发货时间
     */
    @TableField("ship_time")
    private LocalDateTime shipTime;

    /**
     * 完成时间
     */
    @TableField("finish_time")
    private LocalDateTime finishTime;

    /**
     * 取消时间
     */
    @TableField("cancel_time")
    private LocalDateTime cancelTime;

    /**
     * 取消原因
     */
    @TableField("cancel_reason")
    private String cancelReason;

    /**
     * 买家删除
     */
    @TableField("buyer_deleted")
    private Boolean buyerDeleted;

    /**
     * 卖家删除
     */
    @TableField("seller_deleted")
    private Boolean sellerDeleted;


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
