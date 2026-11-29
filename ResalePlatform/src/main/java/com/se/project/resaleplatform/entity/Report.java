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
 * 举报表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("report")
public class Report implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 举报人 user.id
     */
    @TableField("reporter_id")
    private Long reporterId;

    /**
     * PRODUCT/USER
     */
    @TableField("target_type")
    private String targetType;

    /**
     * 被举报对象 id
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * 举报理由
     */
    @TableField("reason")
    private String reason;

    /**
     * PENDING/HANDLED/REJECTED
     */
    @TableField("status")
    private String status;

    /**
     * 处理结论
     */
    @TableField("handle_result")
    private String handleResult;

    /**
     * 处理人 user.id
     */
    @TableField("handler_id")
    private Long handlerId;

    /**
     * 处理时间
     */
    @TableField("handle_time")
    private LocalDateTime handleTime;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
