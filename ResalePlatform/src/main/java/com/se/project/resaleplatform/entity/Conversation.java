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
     * 用户 A id
     */
    @TableField("user_a_id")
    private Long userAId;

    /**
     * 用户B id
     */
    @TableField("user_b_id")
    private Long userBId;

    /**当前用户昵称*/
    @TableField(exist = false)
    private String senderNickname;

    /**当前用户头像 url*/
    @TableField(exist = false)
    private String senderAvatarUrl;

    /**对方昵称*/
    @TableField(exist = false)
    private String receiverNickname;

    /**对方头像 url*/
    @TableField(exist = false)
    private String receiverAvatarUrl;

    /**未读消息数 */
    @TableField(exist = false)
    private Long unread;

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
