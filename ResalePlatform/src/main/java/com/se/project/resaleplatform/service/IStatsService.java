package com.se.project.resaleplatform.service;

import com.se.project.resaleplatform.dto.Result;

/** 统计与操作日志（M7） */
public interface IStatsService {

    Result sellerStats();

    Result adminStats();

    Result logs(Long operatorId, String type, Integer page, Integer size);
}
