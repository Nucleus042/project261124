package com.example.booktalk.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .orderByDesc(OperationLog::getCreateTime)
                .orderByDesc(OperationLog::getId);
        if (StringUtils.isNotBlank(module)) {
            wrapper.eq(OperationLog::getModule, module.trim());
        }
        if (adminId != null) {
            wrapper.eq(OperationLog::getAdminId, adminId);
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
}
