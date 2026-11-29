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
 * 站内通知表
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Getter
@Setter
@TableName("notification")
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 接收人 user.id
     */
    @TableField("receiver_id")
    private Long receiverId;

    /**
     * RESERVATION/ORDER/AUDIT/REPORT/SYSTEM
     */
    @TableField("type")
    private String type;

    /**
     * 标题
     */
    @TableField("title")
    private String title;

    /**
     * 正文
     */
    @TableField("content")
    private String content;

    /**
     * 关联对象类型
     */
    @TableField("ref_type")
    private String refType;

    /**
     * 关联对象 id
     */
    @TableField("ref_id")
    private Long refId;

    /**
     * 已读标记
     */
    @TableField("read_flag")
    private Boolean readFlag;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
