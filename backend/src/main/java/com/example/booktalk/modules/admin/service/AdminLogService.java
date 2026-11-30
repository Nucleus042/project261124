package com.example.booktalk.modules.admin.service;

import com.example.booktalk.modules.admin.entity.OperationLog;
import com.example.booktalk.modules.admin.mapper.OperationLogMapper;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;

/**
 * 管理操作日志：所有管理端写操作统一记录，便于追溯
 */
@Service
public class AdminLogService {

    private final OperationLogMapper operationLogMapper;

    public AdminLogService(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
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
}
