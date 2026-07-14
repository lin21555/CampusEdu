package com.edu.course.service;

import com.edu.course.dto.LoginRequest;
import com.edu.course.dto.RegisterRequest;
import com.edu.course.vo.LoginResponse;
import com.edu.course.vo.UserInfoVO;

/**
 * 认证服务接口
 */
public interface AuthService {

    /** 用户名密码登录，签发 JWT */
    LoginResponse login(LoginRequest req);

    /** 学生自助注册（角色写死 STUDENT） */
    void register(RegisterRequest req);

    /** 获取当前登录用户信息 */
    UserInfoVO me(Long userId);
}
