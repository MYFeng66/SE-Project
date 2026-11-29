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
 * 商品审核记录表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("audit_record")
public class AuditRecord implements Serializable {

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
     * 审核人 user.id
     */
    @TableField("admin_id")
    private Long adminId;

    /**
     * APPROVED/REJECTED
     */
    @TableField("result")
    private String result;

    /**
     * 驳回时必填
     */
    @TableField("reason")
    private String reason;

    /**
     * 审核时间
     */
    @TableField("audit_time")
    private LocalDateTime auditTime;
}
