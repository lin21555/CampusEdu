package com.edu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edu.course.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 取用户主角色代码（取第一条关联） */
    @Select("SELECT r.code FROM sys_user_role ur JOIN sys_role r ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} ORDER BY ur.id ASC LIMIT 1")
    String getRoleCode(@Param("userId") Long userId);

    /** 按角色代码列出启用用户 */
    @Select("SELECT u.* FROM sys_user u JOIN sys_user_role ur ON u.id = ur.user_id " +
            "JOIN sys_role r ON ur.role_id = r.id " +
            "WHERE r.code = #{role} AND u.status = 1 AND u.deleted = 0 " +
            "ORDER BY u.id ASC")
    List<SysUser> listByRole(@Param("role") String role);
}