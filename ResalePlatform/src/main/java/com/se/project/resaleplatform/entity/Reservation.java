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
 * 预约表（同一商品同一买家只允许一条生效预约）
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("reservation")
public class Reservation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 商品 id
     */
    @TableField("product_id")
    private Long productId;

    /**
     * 买家 user.id
     */
    @TableField("buyer_id")
    private Long buyerId;

    /**
     * WAITING/CONFIRMED/CANCELLED/CLOSED
     */
    @TableField("status")
    private String status;

    /**
     * 生效标记，失效置 NULL 以释放唯一键
     */
    @TableField("active_flag")
    private Byte activeFlag;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 取消人 user.id
     */
    @TableField("cancel_by")
    private Long cancelBy;

    /**
     * 取消时间
     */
    @TableField("cancel_time")
    private LocalDateTime cancelTime;

    /**
     * 下架/售罄导致关闭的原因
     */
    @TableField("close_reason")
    private String closeReason;

    /**
     * 确认后生成的订单 id
     */
    @TableField("order_id")
    private Long orderId;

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
