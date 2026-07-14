package com.edu.course.dto;

import lombok.Data;

/**
 * 简单用户信息（用于留言收发件人选择）
 */
@Data
public class UserSimpleVO {
    private Long id;
    private String username;
    private String realName;
    private String role;
}