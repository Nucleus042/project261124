package com.example.booktalk.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.example.booktalk.common.BizException;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 拦截器：开启注解鉴权（@SaCheckLogin / @SaCheckRole），
 * 并对已登录用户实时校验账号状态（被禁用或注销时立即踢下线）。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    private final UserMapper userMapper;

    public SaTokenConfig(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> {
                    if (StpUtil.isLogin()) {
                        long userId = StpUtil.getLoginIdAsLong();
                        User user = userMapper.selectById(userId);
                        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
                            StpUtil.logout(userId);
                            throw new BizException(401, "账号已被禁用或不存在，请重新登录");
                        }
                    }
                }))
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/register", "/api/auth/login");
    }
}
