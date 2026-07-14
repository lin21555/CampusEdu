package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edu.course.common.BizException;
import com.edu.course.dto.LoginRequest;
import com.edu.course.dto.RegisterRequest;
import com.edu.course.entity.SysRole;
import com.edu.course.entity.SysUser;
import com.edu.course.entity.SysUserRole;
import com.edu.course.mapper.SysRoleMapper;
import com.edu.course.mapper.SysUserMapper;
import com.edu.course.mapper.SysUserRoleMapper;
import com.edu.course.service.AuthService;
import com.edu.course.util.JwtUtil;
import com.edu.course.vo.LoginResponse;
import com.edu.course.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 认证服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${jwt.expire-hours}")
    private long expireHours;

    @Override
    public LoginResponse login(LoginRequest req) {
        // 1. 查用户
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername()));
        if (user == null) {
            throw BizException.badRequest("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw BizException.forbidden("账号已被禁用");
        }
        // 2. 校验密码
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw BizException.badRequest("用户名或密码错误");
        }
        // 3. 查角色
        String role = resolveRole(user.getId());
        // 4. 签发 token
        String token = jwtUtil.issue(user.getId(), user.getUsername(), role);
        long expireAt = System.currentTimeMillis() + expireHours * 3600_000L;
        // 5. 拼响应
        UserInfoVO info = toVO(user, role);
        return new LoginResponse(token, expireAt, info);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest req) {
        // 1. 用户名唯一性校验
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername()));
        if (count != null && count > 0) {
            throw BizException.conflict("用户名已被占用");
        }
        // 2. 查学生角色 id
        SysRole studentRole = roleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, "STUDENT"));
        if (studentRole == null) {
            throw BizException.error("系统未配置 STUDENT 角色");
        }
        // 3. 写用户
        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setEmail(req.getEmail());
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        user.setDeleted(0);
        userMapper.insert(user);
        // 4. 写关联
        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(studentRole.getId());
        ur.setCreateTime(LocalDateTime.now());
        ur.setUpdateTime(LocalDateTime.now());
        ur.setDeleted(0);
        userRoleMapper.insert(ur);
        log.info("学生注册成功: userId={}, username={}", user.getId(), user.getUsername());
    }

    @Override
    public UserInfoVO me(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.unauthorized("用户不存在");
        }
        String role = resolveRole(userId);
        return toVO(user, role);
    }

    /** 查用户主角色（一个用户可能有多个角色，取第一个） */
    private String resolveRole(Long userId) {
        SysUserRole ur = userRoleMapper.selectOne(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (ur == null) return null;
        SysRole role = roleMapper.selectById(ur.getRoleId());
        return role == null ? null : role.getCode();
    }

    private UserInfoVO toVO(SysUser user, String role) {
        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setAvatar(user.getAvatar());
        vo.setRole(role);
        vo.setRoleName(roleNameOf(role));
        return vo;
    }

    private String roleNameOf(String code) {
        if (code == null) return "";
        return switch (code) {
            case "ADMIN" -> "管理员";
            case "TEACHER" -> "教师";
            case "STUDENT" -> "学生";
            default -> code;
        };
    }
}
