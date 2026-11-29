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
 * 订单明细表（存下单时快照）
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("order_item")
public class OrderItem implements Serializable {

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
     * 成交单价
     */
    @TableField("price")
    private BigDecimal price;

    /**
     * 数量
     */
    @TableField("quantity")
    private Integer quantity;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
