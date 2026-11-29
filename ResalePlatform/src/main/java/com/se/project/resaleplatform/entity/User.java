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
 * 用户表（买家/卖家/客服/管理员共用）
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 登录手机号
     */
    @TableField("phone")
    private String phone;

    /**
     * 加盐哈希后的密码
     */
    @TableField("password_hash")
    private String passwordHash;

    /**
     * 盐值（用 BCrypt 时可为空）
     */
    @TableField("password_salt")
    private String passwordSalt;

    /**
     * 昵称
     */
    @TableField("nickname")
    private String nickname;

    /**
     * 头像地址
     */
    @TableField("avatar_url")
    private String avatarUrl;

    /**
     * USER/CUSTOMER_SERVICE/ADMIN
     */
    @TableField("role")
    private String role;

    /**
     * NORMAL/BANNED
     */
    @TableField("account_status")
    private String accountStatus;

    /**
     * 封禁原因
     */
    @TableField("ban_reason")
    private String banReason;

    /**
     * 封禁时间
     */
    @TableField("banned_at")
    private LocalDateTime bannedAt;

    /**
     * 最近登录时间
     */
    @TableField("last_login_at")
    private LocalDateTime lastLoginAt;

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
