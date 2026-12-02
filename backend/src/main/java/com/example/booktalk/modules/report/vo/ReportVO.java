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
    /** 被举报内容的完整文本 */
    private String targetContent;
    /** 书评所属书籍 ID（targetType=review 时） */
    private Long targetBookId;
    private Long targetOwnerId;
    private String targetOwnerName;
    private String targetTypeName;
}