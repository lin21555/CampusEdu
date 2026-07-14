package com.edu.course.vo;

import lombok.Data;

/**
 * 用户信息 VO
 * - 不含密码
 */
@Data
public class UserInfoVO {

    private Long id;
    private String username;
    private String realName;
    private String avatar;
    private String role;
    private String roleName;
}
