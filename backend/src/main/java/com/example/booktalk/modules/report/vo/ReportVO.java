package com.example.booktalk.modules.report.vo;

import com.example.booktalk.modules.report.entity.Report;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReportVO extends Report {

    private String reporterName;
    /** 被举报内容的标题或摘要 */
    private String targetTitle;
    private Long targetOwnerId;
    private String targetOwnerName;
    private String targetTypeName;
}