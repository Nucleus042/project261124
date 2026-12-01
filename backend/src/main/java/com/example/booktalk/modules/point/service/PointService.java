package com.example.booktalk.modules.point.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.point.entity.PointLog;
import com.example.booktalk.modules.point.mapper.PointLogMapper;
import com.example.booktalk.modules.point.vo.LevelInfo;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PointService {

    private final UserMapper userMapper;
    private final PointLogMapper pointLogMapper;

    public PointService(UserMapper userMapper, PointLogMapper pointLogMapper) {
        this.userMapper = userMapper;
        this.pointLogMapper = pointLogMapper;
    }

    /**
     * 发放积分并记录流水，支持按业务引用去重与每日次数上限防刷
     */
    @Transactional
    public boolean award(Long userId, String action, int delta, String refType, Long refId,
                         String remark, boolean uniqueByRef, int dailyLimit) {
        if (userId == null || delta <= 0) {
            return false;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return false;
        }
        if (uniqueByRef && refType != null && refId != null) {
            Long exists = pointLogMapper.selectCount(new LambdaQueryWrapper<PointLog>()
                    .eq(PointLog::getUserId, userId)
                    .eq(PointLog::getAction, action)
                    .eq(PointLog::getRefType, refType)
                    .eq(PointLog::getRefId, refId));
            if (exists != null && exists > 0) {
                return false;
            }
        }
        if (dailyLimit > 0) {
            LocalDateTime todayStart = LocalDate.now().atStartOfDay();
            Long todayCount = pointLogMapper.selectCount(new LambdaQueryWrapper<PointLog>()
                    .eq(PointLog::getUserId, userId)
                    .eq(PointLog::getAction, action)
                    .ge(PointLog::getCreateTime, todayStart));
            if (todayCount != null && todayCount >= dailyLimit) {
                return false;
            }
        }

        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .setSql("points = COALESCE(points, 0) + " + delta));
        User latest = userMapper.selectById(userId);
        int balance = latest != null && latest.getPoints() != null
                ? latest.getPoints()
                : (user.getPoints() == null ? 0 : user.getPoints()) + delta;

        PointLog log = new PointLog();
        log.setUserId(userId);
        log.setAction(action);
        log.setDelta(delta);
        log.setBalance(balance);
        log.setRefType(refType);
        log.setRefId(refId);
        if (remark != null && remark.length() > 255) {
            remark = remark.substring(0, 252) + "...";
        }
        log.setRemark(remark);
        pointLogMapper.insert(log);
        return true;
    }

    public PageResult<PointLog> myLogs(PageQuery query) {
        Long userId = SecurityUtils.userId();
        Page<PointLog> page = pointLogMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()),
                new LambdaQueryWrapper<PointLog>()
                        .eq(PointLog::getUserId, userId)
                        .orderByDesc(PointLog::getCreateTime)
                        .orderByDesc(PointLog::getId));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public Map<String, Object> rules() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("levels", LevelInfo.TIERS);
        data.put("actions", List.of(
                Map.of("action", "review", "name", "发表新书评", "points", 10, "limit", "每本书首次发表"),
                Map.of("action", "review_featured", "name", "书评获评精选", "points", 20, "limit", "每篇书评 1 次"),
                Map.of("action", "booklist", "name", "创建主题书单", "points", 15, "limit", "每日最多 3 次"),
                Map.of("action", "post", "name", "发布论坛帖子", "points", 10, "limit", "每日最多 5 次"),
                Map.of("action", "recommend_approved", "name", "推荐书籍通过审核", "points", 30, "limit", "每次通过")
        ));
        return data;
    }
}
