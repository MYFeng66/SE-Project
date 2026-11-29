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
 * 特权账号邀请码表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("invite_code")
public class InviteCode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 邀请码
     */
    @TableField("code")
    private String code;

    /**
     * 可开通角色：CUSTOMER_SERVICE/ADMIN
     */
    @TableField("role")
    private String role;

    /**
     * 生成人 user.id
     */
    @TableField("created_by")
    private Long createdBy;

    /**
     * 使用人 user.id
     */
    @TableField("used_by")
    private Long usedBy;

    /**
     * 是否已使用
     */
    @TableField("used")
    private Boolean used;

    /**
     * 过期时间
     */
    @TableField("expire_time")
    private LocalDateTime expireTime;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
