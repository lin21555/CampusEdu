package com.edu.course.service;

import com.edu.course.vo.EnrolledCourseVO;

import java.util.List;

/**
 * 学习域服务：选课、进度、笔记
 */
public interface LearnService {

    // ============ 选课 ============

    /** 学生选课（重复选课抛 BizException.conflict） */
    void enroll(Long userId, Long courseId);

    /** 取消选课 */
    void unenroll(Long userId, Long courseId);

    /** 是否已选 */
    boolean isEnrolled(Long userId, Long courseId);

    /** 我的选课列表（含每门课的进度） */
    List<EnrolledCourseVO> myCourses(Long userId);

    // ============ 进度（实现由 ProgressService，本接口仅声明） ============

    // ============ 笔记（实现由 NoteService，本接口仅声明） ============
}