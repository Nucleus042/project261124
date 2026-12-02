package com.example.booktalk.modules.user.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.point.vo.LevelInfo;
import com.example.booktalk.modules.user.dto.ChangePasswordDTO;
import com.example.booktalk.modules.user.dto.LoginDTO;
import com.example.booktalk.modules.user.dto.ProfileDTO;
import com.example.booktalk.modules.user.dto.RegisterDTO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import com.example.booktalk.modules.user.vo.UserVO;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final ContentGuard contentGuard;

    public UserService(UserMapper userMapper, ContentGuard contentGuard) {
        this.userMapper = userMapper;
        this.contentGuard = contentGuard;
    }

    // ------------------------------------------------------------------ 注册 / 登录

    public UserVO register(RegisterDTO dto) {
        String username = dto.getUsername().trim();
        String nickname = StringUtils.isBlank(dto.getNickname()) ? username : dto.getNickname().trim();
        String email = StringUtils.isBlank(dto.getEmail()) ? null : dto.getEmail().trim();
        contentGuard.checkSensitive(username, nickname);

        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BizException("该用户名已被注册");
        }
        if (email != null) {
            Long emailExists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getEmail, email));
            if (emailExists != null && emailExists > 0) {
                throw new BizException("该邮箱已被注册");
            }
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        user.setNickname(nickname);
        user.setEmail(email);
        user.setRole("user");
        user.setStatus(1);
        user.setPoints(0);
        userMapper.insert(user);
        return toVO(user);
    }

    public User login(LoginDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername().trim()).last("limit 1"));
        if (user == null || !BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("账号已被禁用，请联系管理员");
        }
        return user;
    }

    public UserVO me() {
        return toVO(require(SecurityUtils.userId()));
    }

    public void updateProfile(ProfileDTO dto) {
        User user = require(SecurityUtils.userId());
        String nickname = dto.getNickname() == null ? "" : dto.getNickname().trim();
        if (nickname.isEmpty()) {
            throw new BizException("昵称不能为空");
        }
        String bio = StringUtils.isBlank(dto.getBio()) ? null : dto.getBio().trim();
        contentGuard.checkSensitive(nickname, bio);
        String safeAvatar = contentGuard.validateImageUrl(dto.getAvatar(), "头像地址");
        safeAvatar = StringUtils.isBlank(safeAvatar) ? null : safeAvatar;
        String email = StringUtils.isBlank(dto.getEmail()) ? null : dto.getEmail().trim();

        String currentNickname = StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname().trim();
        String currentEmail = StringUtils.isBlank(user.getEmail()) ? null : user.getEmail().trim();
        String currentAvatar = StringUtils.isBlank(user.getAvatar()) ? null : user.getAvatar().trim();
        String currentBio = StringUtils.isBlank(user.getBio()) ? null : user.getBio().trim();

        if (Objects.equals(nickname, currentNickname)
                && Objects.equals(email, currentEmail)
                && Objects.equals(safeAvatar, currentAvatar)
                && Objects.equals(bio, currentBio)) {
            throw new BizException("资料未发生变化");
        }

        if (email != null && !Objects.equals(email, user.getEmail())) {
            Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getEmail, email).ne(User::getId, user.getId()));
            if (exists != null && exists > 0) {
                throw new BizException("该邮箱已被其他账号使用");
            }
        }
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, user.getId())
                .set(User::getNickname, nickname)
                .set(User::getEmail, email)
                .set(User::getAvatar, safeAvatar)
                .set(User::getBio, bio));
    }

    public void changePassword(ChangePasswordDTO dto) {
        User user = require(SecurityUtils.userId());
        if (!BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        User update = new User();
        update.setId(user.getId());
        update.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        userMapper.updateById(update);
        StpUtil.logout(user.getId());
    }

    // ------------------------------------------------------------------ 查询与辅助

    public User require(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        return user;
    }

    public User findById(Long id) {
        return id == null ? null : userMapper.selectById(id);
    }

    public Map<Long, User> mapByIds(Collection<Long> ids) {
        List<Long> distinct = ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (distinct.isEmpty()) {
            return new HashMap<>();
        }
        return userMapper.selectBatchIds(distinct).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
    }

    public UserVO toVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setBio(user.getBio());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setPoints(user.getPoints());
        LevelInfo levelInfo = LevelInfo.fromPoints(user.getPoints());
        vo.setLevel(levelInfo.getLevel());
        vo.setLevelName(levelInfo.getLevelName());
        vo.setNextLevelPoints(levelInfo.getNextLevelPoints());
        vo.setCreateTime(user.getCreateTime());
        vo.setAdmin(SecurityUtils.hasAdminRole(user.getRole()));
        vo.setSuperAdmin(SecurityUtils.isSuperAdminRole(user.getRole()));
        return vo;
    }

    public PageResult<UserVO> adminPage(PageQuery query) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.isNotBlank(query.getKeyword())) {
            wrapper.and(w -> w.like(User::getUsername, query.getKeyword())
                    .or().like(User::getNickname, query.getKeyword())
                    .or().like(User::getEmail, query.getKeyword()));
        }
        wrapper.orderByDesc(User::getCreateTime);
        Page<User> page = userMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<UserVO> records = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态取值不合法");
        }
        if (Objects.equals(id, SecurityUtils.userId()) && status == 0) {
            throw new BizException("不能禁用当前登录账号");
        }
        User user = require(id);
        if (SecurityUtils.isSuperAdminRole(user.getRole())) {
            throw new BizException(403, "不能禁用或修改超级管理员状态");
        }
        if (SecurityUtils.hasAdminRole(user.getRole()) && !SecurityUtils.isSuperAdmin()) {
            throw new BizException(403, "普通管理员无权操作其他管理员账号");
        }
        User update = new User();
        update.setId(user.getId());
        update.setStatus(status);
        userMapper.updateById(update);
        if (status == 0) {
            StpUtil.kickout(id);
        }
    }

    @Transactional
    public void updateRole(Long id, String role) {
        if (!SecurityUtils.isSuperAdmin()) {
            throw new BizException(403, "仅超级管理员可调整用户角色");
        }
        if (Objects.equals(id, SecurityUtils.userId())) {
            throw new BizException("不能修改自己的角色");
        }
        if (SecurityUtils.isSuperAdminRole(role)) {
            throw new BizException(403, "不支持直接分配超级管理员角色");
        }
        User user = require(id);
        if (SecurityUtils.isSuperAdminRole(user.getRole())) {
            throw new BizException(403, "不能修改超级管理员角色");
        }
        User update = new User();
        update.setId(user.getId());
        update.setRole(role);
        userMapper.updateById(update);
    }

    public List<Long> findIdsByAccount(String account) {
        if (StringUtils.isBlank(account)) {
            return List.of();
        }
        String kw = account.trim();
        return userMapper.selectList(new LambdaQueryWrapper<User>()
                        .and(w -> w.like(User::getUsername, kw).or().like(User::getNickname, kw)))
                .stream().map(User::getId).collect(Collectors.toList());
    }

    public List<User> listAdminUsers() {
        return userMapper.selectList(new LambdaQueryWrapper<User>()
                .and(w -> w.like(User::getRole, "admin"))
                .orderByAsc(User::getId));
    }

    public long countAll() {
        return userMapper.selectCount(null);
    }
}
