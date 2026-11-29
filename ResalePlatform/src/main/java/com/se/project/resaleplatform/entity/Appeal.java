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
 * 封禁申诉表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("appeal")
public class Appeal implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 申诉人 user.id
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 申诉理由
     */
    @TableField("reason")
    private String reason;

    /**
     * PENDING/AGREED/REJECTED
     */
    @TableField("status")
    private String status;

    /**
     * 管理员审核备注
     */
    @TableField("audit_result")
    private String auditResult;

    /**
     * 审核人 user.id
     */
    @TableField("auditor_id")
    private Long auditorId;

    /**
     * 审核时间
     */
    @TableField("audit_time")
    private LocalDateTime auditTime;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
