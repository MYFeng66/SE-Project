package com.se.project.resaleplatform.dto.query;

import lombok.Data;

/** 会话历史消息查询参数（游标分页） */
@Data
public class MessageQuery {
    private Long afterId;
    private Long beforeId;
    private Integer size = 50;
}
