package com.example.booktalk.modules.admin.vo;

import com.example.booktalk.modules.book.vo.BookVO;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class StatsVO {

    private long totalUsers;
    private long totalBooks;
    private long totalReviews;
    private long totalPosts;
    private long totalBookLists;
    private long totalMarks;
    private long todayNewUsers;
    private long todayNewReviews;
    private long pendingRecommends;
    private long pendingReports;
    private List<BookVO> hotBooks;
    private String trendRange;
    private List<Map<String, Object>> weeklyTrend;
    private List<Map<String, Object>> categoryStats;
}