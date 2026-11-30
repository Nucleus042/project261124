package com.example.booktalk.security;

import cn.dev33.satoken.stp.StpUtil;
import com.example.booktalk.common.BizException;

/**
 * 当前登录用户与越权校验
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long userId() {
        return StpUtil.getLoginIdAsLong();
    }

    public static Long userIdOrNull() {
        return StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
    }

    public static boolean isAdmin() {
        return StpUtil.isLogin() && StpUtil.hasRole("admin");
    }

    /**
     * 仅允许资源所有者或管理员操作
     */
    public static void checkOwnerOrAdmin(Long ownerId) {
        if (isAdmin()) {
            return;
        }
        Long current = userId();
        if (ownerId == null || !ownerId.equals(current)) {
            throw new BizException(403, "无权操作他人内容");
        }
    }
}
