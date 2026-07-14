package com.edu.course.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    /** JWT token */
    private String token;
    /** 过期时间（毫秒时间戳） */
    private Long expireAt;
    /** 用户基本信息 */
    private UserInfoVO userInfo;
}
