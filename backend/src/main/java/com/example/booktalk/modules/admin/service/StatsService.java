package com.example.booktalk.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.booktalk.modules.admin.vo.StatsVO;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.service.BookService;
import com.example.booktalk.modules.book.service.CategoryService;
import com.example.booktalk.modules.book.vo.CategoryTreeVO;
import com.example.booktalk.modules.booklist.entity.BookList;
import com.example.booktalk.modules.booklist.mapper.BookListMapper;
import com.example.booktalk.modules.forum.entity.Post;
import com.example.booktalk.modules.forum.mapper.PostMapper;
import com.example.booktalk.modules.mark.mapper.BookMarkMapper;
import com.example.booktalk.modules.recommend.entity.Recommend;
import com.example.booktalk.modules.recommend.mapper.RecommendMapper;
import com.example.booktalk.modules.report.entity.Report;
import com.example.booktalk.modules.report.mapper.ReportMapper;
import com.example.booktalk.modules.review.entity.Review;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final UserMapper userMapper;
    private final BookMapper bookMapper;
    private final ReviewMapper reviewMapper;
    private final PostMapper postMapper;
    private final BookListMapper bookListMapper;
    private final RecommendMapper recommendMapper;
    private final ReportMapper reportMapper;
    private final BookMarkMapper bookMarkMapper;
    private final BookService bookService;
    private final CategoryService categoryService;

    public StatsService(UserMapper userMapper, BookMapper bookMapper, ReviewMapper reviewMapper,
                        PostMapper postMapper, BookListMapper bookListMapper,
                        RecommendMapper recommendMapper, ReportMapper reportMapper,
                        BookMarkMapper bookMarkMapper, BookService bookService,
                        CategoryService categoryService) {
        this.userMapper = userMapper;
        this.bookMapper = bookMapper;
        this.reviewMapper = reviewMapper;
        this.postMapper = postMapper;
        this.bookListMapper = bookListMapper;
        this.recommendMapper = recommendMapper;
        this.reportMapper = reportMapper;
        this.bookMarkMapper = bookMarkMapper;
        this.bookService = bookService;
        this.categoryService = categoryService;
    }

    public StatsVO stats() {
        return stats("7d");
    }

    public StatsVO stats(String range) {
        String normalizedRange = normalizeRange(range);
        StatsVO vo = new StatsVO();
        vo.setTotalUsers(count(userMapper.selectCount(null)));
        vo.setTotalBooks(count(bookMapper.selectCount(new LambdaQueryWrapper<Book>().eq(Book::getStatus, 1))));
        vo.setTotalReviews(count(reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getStatus, 1))));
        vo.setTotalPosts(count(postMapper.selectCount(new LambdaQueryWrapper<Post>().eq(Post::getStatus, 1))));
        vo.setTotalBookLists(count(bookListMapper.selectCount(new LambdaQueryWrapper<BookList>().eq(BookList::getIsPublic, 1))));
        vo.setTotalMarks(count(bookMarkMapper.selectCount(null)));

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        vo.setTodayNewUsers(count(userMapper.selectCount(new LambdaQueryWrapper<User>()
                .ge(User::getCreateTime, todayStart))));
        vo.setTodayNewReviews(count(reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getStatus, 1)
                .ge(Review::getCreateTime, todayStart))));
        vo.setPendingRecommends(count(recommendMapper.selectCount(new LambdaQueryWrapper<Recommend>()
                .eq(Recommend::getStatus, 0))));
        vo.setPendingReports(count(reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getStatus, 0))));
        vo.setHotBooks(bookService.hot(5));
        vo.setTrendRange(normalizedRange);
        vo.setWeeklyTrend(trend(normalizedRange));
        vo.setCategoryStats(categoryDistribution());
        return vo;
    }

    private String normalizeRange(String range) {
        if ("30d".equalsIgnoreCase(range)) {
            return "30d";
        }
        if ("90d".equalsIgnoreCase(range)) {
            return "90d";
        }
        return "7d";
    }

    private List<Map<String, Object>> categoryDistribution() {
        List<CategoryTreeVO> tree = categoryService.tree();
        List<Map<String, Object>> list = new ArrayList<>();
        for (CategoryTreeVO node : tree) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", node.getId());
            item.put("name", node.getName());
            item.put("count", node.getBookCount());
            list.add(item);
        }
        return list;
    }

    /** 前台首页展示的公开统计 */
    public java.util.Map<String, Object> summary() {
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("books", count(bookMapper.selectCount(new LambdaQueryWrapper<Book>().eq(Book::getStatus, 1))));
        data.put("reviews", count(reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getStatus, 1))));
        data.put("posts", count(postMapper.selectCount(new LambdaQueryWrapper<Post>().eq(Post::getStatus, 1))));
        data.put("users", count(userMapper.selectCount(null)));
        data.put("bookLists", count(bookListMapper.selectCount(new LambdaQueryWrapper<BookList>().eq(BookList::getIsPublic, 1))));
        return data;
    }
    /** 近 7 天 / 30 天 / 一季度（90 天按周汇总）的新增量趋势 */
    private List<Map<String, Object>> trend(String range) {
        int days = switch (range) {
            case "30d" -> 30;
            case "90d" -> 90;
            default -> 7;
        };
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        LocalDateTime startTime = start.atStartOfDay();

        Map<String, Long> users = daily(userMapper.selectMaps(new QueryWrapper<User>()
                .select("DATE(create_time) AS d", "COUNT(*) AS c")
                .ge("create_time", startTime)
                .groupBy("DATE(create_time)")));
        Map<String, Long> reviews = daily(reviewMapper.selectMaps(new QueryWrapper<Review>()
                .select("DATE(create_time) AS d", "COUNT(*) AS c")
                .eq("status", 1)
                .ge("create_time", startTime)
                .groupBy("DATE(create_time)")));
        Map<String, Long> posts = daily(postMapper.selectMaps(new QueryWrapper<Post>()
                .select("DATE(create_time) AS d", "COUNT(*) AS c")
                .eq("status", 1)
                .ge("create_time", startTime)
                .groupBy("DATE(create_time)")));
        Map<String, Long> bookLists = daily(bookListMapper.selectMaps(new QueryWrapper<BookList>()
                .select("DATE(create_time) AS d", "COUNT(*) AS c")
                .eq("is_public", 1)
                .ge("create_time", startTime)
                .groupBy("DATE(create_time)")));

        List<Map<String, Object>> result = new ArrayList<>();
        if ("90d".equals(range)) {
            LocalDate cursor = start;
            while (!cursor.isAfter(end)) {
                LocalDate bucketEnd = cursor.plusDays(6);
                if (bucketEnd.isAfter(end)) {
                    bucketEnd = end;
                }
                long u = 0;
                long r = 0;
                long p = 0;
                long l = 0;
                for (LocalDate d = cursor; !d.isAfter(bucketEnd); d = d.plusDays(1)) {
                    String key = d.toString();
                    u += users.getOrDefault(key, 0L);
                    r += reviews.getOrDefault(key, 0L);
                    p += posts.getOrDefault(key, 0L);
                    l += bookLists.getOrDefault(key, 0L);
                }
                Map<String, Object> row = new HashMap<>();
                row.put("date", cursor + " ~ " + bucketEnd);
                row.put("label", cursor.toString().substring(5));
                row.put("users", u);
                row.put("reviews", r);
                row.put("posts", p);
                row.put("bookLists", l);
                result.add(row);
                cursor = bucketEnd.plusDays(1);
            }
            return result;
        }

        for (int i = 0; i < days; i++) {
            String date = start.plusDays(i).toString();
            Map<String, Object> row = new HashMap<>();
            row.put("date", date);
            row.put("label", date.substring(5));
            row.put("users", users.getOrDefault(date, 0L));
            row.put("reviews", reviews.getOrDefault(date, 0L));
            row.put("posts", posts.getOrDefault(date, 0L));
            row.put("bookLists", bookLists.getOrDefault(date, 0L));
            result.add(row);
        }
        return result;
    }

    private Map<String, Long> daily(List<Map<String, Object>> rows) {
        Map<String, Long> map = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object date = row.get("d");
            Object count = row.get("c");
            if (date != null && count != null) {
                map.put(date.toString(), Long.parseLong(count.toString()));
            }
        }
        return map;
    }

    private long count(Long value) {
        return value == null ? 0 : value;
    }
}
