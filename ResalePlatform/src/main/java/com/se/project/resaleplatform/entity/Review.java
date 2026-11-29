package com.se.project.resaleplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 评价表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("review")
public class Review implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 订单 id，一单一评
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 评价人 user.id
     */
    @TableField("buyer_id")
    private Long buyerId;

    /**
     * 被评卖家 user.id
     */
    @TableField("seller_id")
    private Long sellerId;

    /**
     * 1~5 星
     */
    @TableField("rating")
    private Byte rating;

    /**
     * 评价内容
     */
    @TableField("content")
    private String content;

    /**
     * 图片地址，逗号分隔
     */
    @TableField("images")
    private String images;

    /**
     * 追评内容
     */
    @TableField("append_content")
    private String appendContent;

    /**
     * 追评时间
     */
    @TableField("append_time")
    private LocalDateTime appendTime;

    /**
     * 逻辑删除
     */
    @TableField("deleted")
    @TableLogic
    private Boolean deleted;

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
