package com.edu.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学生自助注册 DTO
 * - 角色写死 STUDENT
 * - 真实姓名为选填
 */
@Data
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度 3-20")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 30, message = "密码长度 6-30")
    private String password;

    /** 真实姓名，可选 */
    private String realName;

    /** 邮箱，可选 */
    private String email;
}
