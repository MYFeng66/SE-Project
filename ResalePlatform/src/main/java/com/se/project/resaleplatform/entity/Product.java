package com.se.project.resaleplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 商品表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("product")
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 卖家 user.id
     */
    @TableField("seller_id")
    private Long sellerId;

    /**
     *  卖家昵称
     * */
    @TableField(exist = false)
    private String sellerNickname;

    /**
     *  卖家头像
     * */
    @TableField(exist = false)
    private String sellerAvatarUrl;

    /**
     * 标题
     */
    @TableField("title")
    private String title;

    /**
     *  封面
     * */
    @TableField(exist = false)
    private String cover;            // 封面（第一张图）

    /**
     *  完整图片集
     * */
    @TableField(exist = false)
    private List<String> images;     // 详情图，按 sort_no

    /**
     *  是否可预约
     * */
    @TableField(exist = false)
    private Boolean canBeReserved;   // 仅 PUBLISHED 可预约


    /**
     * 描述
     */
    @TableField("description")
    private String description;

    /**
     * 价格，>= 0.01
     */
    @TableField("price")
    private BigDecimal price;

    /**
     * TEXTBOOK/ELECTRONICS/DAILY_GOODS/BIKE/CLOTHING/SPORTS/INSTRUMENT/OTHER
     */
    @TableField("category")
    private String category;

    /**
     * DRAFT/PENDING/PUBLISHED/SOLD_OUT/OFFLINE/DELETED
     */
    @TableField("status")
    private String status;

    /**
     * 审核驳回原因
     */
    @TableField("reject_reason")
    private String rejectReason;

    /**
     * 浏览量，HOT 排序用
     */
    @TableField("view_count")
    private Integer viewCount;

    /**
     * 提交审核时间
     */
    @TableField("submit_time")
    private LocalDateTime submitTime;

    /**
     * 审核通过时间
     */
    @TableField("publish_time")
    private LocalDateTime publishTime;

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
