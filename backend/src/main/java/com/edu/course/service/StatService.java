package com.edu.course.service;

import com.edu.course.vo.StatOverviewVO;

/**
 * 数据看板
 * - 根据当前用户角色返回不同视角
 */
public interface StatService {

    /**
     * 概览数据
     * @param userId 当前用户 id
     * @param role   当前用户角色 ADMIN/TEACHER/STUDENT
     * @param days   折线图天数（默认 7）
     */
    StatOverviewVO overview(Long userId, String role, Integer days);
}