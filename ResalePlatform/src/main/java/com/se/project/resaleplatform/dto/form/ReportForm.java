package com.se.project.resaleplatform.dto.form;

import lombok.Data;

@Data
public class ReportForm {
    private String targetType;
    private Long targetId;
    private String reason;
}
