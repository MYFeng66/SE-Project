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
 * 操作日志表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("operation_log")
public class OperationLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 操作人 user.id
     */
    @TableField("operator_id")
    private Long operatorId;

    /**
     * 操作时角色
     */
    @TableField("operator_role")
    private String operatorRole;

    /**
     * 如 PRODUCT_OFFLINE、USER_BAN
     */
    @TableField("operate_type")
    private String operateType;

    /**
     * 目标类型
     */
    @TableField("target_type")
    private String targetType;

    /**
     * 目标 id
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * SUCCESS/FAIL
     */
    @TableField("result")
    private String result;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 操作 IP
     */
    @TableField("ip")
    private String ip;

    /**
     * 操作时间
     */
    @TableField("operate_time")
    private LocalDateTime operateTime;
}
