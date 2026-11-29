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
 * 商品状态流转记录表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("product_status_change")
public class ProductStatusChange implements Serializable {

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
     * 原状态，新建时为空
     */
    @TableField("from_status")
    private String fromStatus;

    /**
     * 目标状态
     */
    @TableField("to_status")
    private String toStatus;

    /**
     * 操作人，系统操作时为空
     */
    @TableField("operator_id")
    private Long operatorId;

    /**
     * 操作人角色
     */
    @TableField("operator_role")
    private String operatorRole;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 变更时间
     */
    @TableField("change_time")
    private LocalDateTime changeTime;
}
