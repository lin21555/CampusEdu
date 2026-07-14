package com.edu.course.util;

import com.edu.course.common.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Spring Security 上下文工具
 * - Controller / Service 中获取当前登录用户
 */
public class SecurityUtil {

    private SecurityUtil() {}

    /** 当前登录用户 id（未登录抛 401） */
    public static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getDetails() == null) {
            throw BizException.unauthorized("未登录");
        }
        Object details = auth.getDetails();
        if (details instanceof LoginUser loginUser) {
            return loginUser.getUserId();
        }
        throw BizException.unauthorized("未登录");
    }

    /** 当前登录用户名（未登录返回 null） */
    public static String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getDetails() == null) return null;
        Object details = auth.getDetails();
        if (details instanceof LoginUser loginUser) {
            return loginUser.getUsername();
        }
        return null;
    }

    /** 当前角色（未登录返回 null） */
    public static String currentRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getDetails() == null) return null;
        Object details = auth.getDetails();
        if (details instanceof LoginUser loginUser) {
            return loginUser.getRole();
        }
        return null;
    }
}
