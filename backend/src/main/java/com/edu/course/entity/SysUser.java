package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户实体
 * - 密码字段 BCrypt 加密存储
 * - status: 0=禁用 1=启用
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /** 登录名 */
    private String username;
    /** 密码（BCrypt 加密） */
    private String password;
    /** 真实姓名 */
    private String realName;
    /** 头像 URL */
    private String avatar;
    /** 手机号 */
    private String phone;
    /** 邮箱 */
    private String email;
    /** 状态：0=禁用 1=启用 */
    private Integer status;
}
