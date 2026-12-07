package com.se.project.resaleplatform.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName("chat_conversation")
public class Conversation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户 id
     */
    @TableField("buyer_id")
    private Long userId;

    /**
     * 卖家 id
     */
    @TableField("seller_id")
    private Long sellerId;

    /**卖家昵称*/
    @TableField(exist = false)
    private String sellerNickname;

    /**卖家头像 url*/
    @TableField(exist = false)
    private String sellerAvatarUrl;

    /**
     * 最后一条信息
     */
    @TableField("last_message")
    private String lastMessage;

    /**
     * 最后一条时间
     */
    @TableField("last_time")
    private LocalDateTime lastTime;


    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
