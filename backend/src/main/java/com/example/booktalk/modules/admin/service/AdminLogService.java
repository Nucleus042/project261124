package com.example.booktalk.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.admin.entity.OperationLog;
import com.example.booktalk.modules.admin.mapper.OperationLogMapper;
import com.example.booktalk.modules.admin.vo.OperationLogVO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理操作日志：所有管理端写操作统一记录，便于追溯
 */
@Service
public class AdminLogService {

    private final OperationLogMapper operationLogMapper;
    private final UserService userService;

    public AdminLogService(OperationLogMapper operationLogMapper, UserService userService) {
        this.operationLogMapper = operationLogMapper;
        this.userService = userService;
    }

    public void log(String module, String action, String targetType, Long targetId, String detail) {
        Long adminId = SecurityUtils.userIdOrNull();
        if (adminId == null) {
            return;
        }
        OperationLog log = new OperationLog();
        log.setAdminId(adminId);
        log.setModule(module);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        if (detail != null && detail.length() > 500) {
            detail = detail.substring(0, 497) + "...";
        }
        log.setDetail(detail);
        operationLogMapper.insert(log);
    }

    public PageResult<OperationLogVO> page(PageQuery query, String module, Long adminId) {
        return page(query, module, adminId, null);
    }

    public PageResult<OperationLogVO> page(PageQuery query, String module, Long adminId, String adminAccount) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .orderByDesc(OperationLog::getCreateTime)
                .orderByDesc(OperationLog::getId);
        if (StringUtils.isNotBlank(module)) {
            wrapper.eq(OperationLog::getModule, module.trim());
        }
        if (adminId != null) {
            wrapper.eq(OperationLog::getAdminId, adminId);
        } else if (StringUtils.isNotBlank(adminAccount)) {
            List<Long> matchedIds = userService.findIdsByAccount(adminAccount);
            if (matchedIds == null || matchedIds.isEmpty()) {
                return PageResult.of(List.of(), 0, query.getCurrent(), query.getSize());
            }
            wrapper.in(OperationLog::getAdminId, matchedIds);
        }
        if (StringUtils.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(OperationLog::getAction, kw).or().like(OperationLog::getDetail, kw));
        }
        Page<OperationLog> page = operationLogMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<OperationLog> records = page.getRecords();
        Set<Long> adminIds = records.stream().map(OperationLog::getAdminId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> admins = userService.mapByIds(adminIds);

        List<OperationLogVO> vos = new ArrayList<>();
        for (OperationLog item : records) {
            OperationLogVO vo = new OperationLogVO();
            vo.setId(item.getId());
            vo.setAdminId(item.getAdminId());
            vo.setModule(item.getModule());
            vo.setAction(item.getAction());
            vo.setTargetType(item.getTargetType());
            vo.setTargetId(item.getTargetId());
            vo.setDetail(item.getDetail());
            vo.setCreateTime(item.getCreateTime());
            User admin = admins.get(item.getAdminId());
            vo.setAdminUsername(admin == null ? "-" : admin.getUsername());
            vo.setAdminNickname(admin == null ? "已注销管理员"
                    : StringUtils.isBlank(admin.getNickname()) ? admin.getUsername() : admin.getNickname());
            vos.add(vo);
        }
        return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public List<Map<String, Object>> listOperators() {
        Set<Long> ids = new LinkedHashSet<>();
        List<User> adminUsers = userService.listAdminUsers();
        if (adminUsers != null) {
            for (User u : adminUsers) {
                ids.add(u.getId());
            }
        }
        List<Map<String, Object>> logAdminRows = operationLogMapper.selectMaps(
                new QueryWrapper<OperationLog>().select("DISTINCT admin_id"));
        if (logAdminRows != null) {
            for (Map<String, Object> row : logAdminRows) {
                Object val = row.get("admin_id");
                if (val != null) {
                    ids.add(Long.parseLong(val.toString()));
                }
            }
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, User> userMap = userService.mapByIds(ids);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Long id : ids) {
            User user = userMap.get(id);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", id);
            item.put("username", user == null ? "deleted#" + id : user.getUsername());
            item.put("nickname", user == null ? "已注销管理员"
                    : (StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname()));
            item.put("role", user == null ? "user" : user.getRole());
            result.add(item);
        }
        return result;
    }
}
