package com.example.booktalk.security;

import cn.dev33.satoken.stp.StpInterface;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Sa-Token 角色数据源：从 user.role 读取（多角色逗号分隔）
 */
@Component
public class StpInterfaceImpl implements StpInterface {

    private final UserMapper userMapper;

    public StpInterfaceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return new ArrayList<>();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        List<String> roles = new ArrayList<>();
        if (loginId == null) {
            return roles;
        }
        User user = userMapper.selectById(Long.valueOf(loginId.toString()));
        if (user == null || user.getStatus() == null || user.getStatus() == 0
                || StringUtils.isBlank(user.getRole())) {
            return roles;
        }
        Arrays.stream(user.getRole().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .forEach(role -> {
                    if (!roles.contains(role)) {
                        roles.add(role);
                    }
                    if ("super_admin".equals(role) && !roles.contains("admin")) {
                        roles.add("admin");
                    }
                });
        return roles;
    }
}
