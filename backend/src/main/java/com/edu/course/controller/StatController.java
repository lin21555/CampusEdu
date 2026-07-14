package com.edu.course.controller;

import com.edu.course.common.Result;
import com.edu.course.service.StatService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.StatOverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据看板（按当前用户角色返回不同视角）
 */
@RestController
@RequestMapping("/api/stat")
@PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT')")
@RequiredArgsConstructor
public class StatController {

    private final StatService statService;

    @GetMapping("/overview")
    public Result<StatOverviewVO> overview(@RequestParam(required = false, defaultValue = "7") Integer days) {
        return Result.success(statService.overview(
                SecurityUtil.currentUserId(),
                SecurityUtil.currentRole(),
                days));
    }
}