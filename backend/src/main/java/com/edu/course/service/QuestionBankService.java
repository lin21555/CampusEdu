package com.edu.course.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.PageResult;
import com.edu.course.dto.QuestionQuery;
import com.edu.course.dto.QuestionSaveRequest;
import com.edu.course.vo.QuestionVO;

/**
 * 题库服务
 */
public interface QuestionBankService {
    /** 分页查询（按课程 / 章节 / 题型 / 关键词），教师只看自己课程的题 */
    PageResult<QuestionVO> page(QuestionQuery query, Long userId, String role);

    /** 新增 / 更新（教师只能改自己课程的题） */
    QuestionVO save(QuestionSaveRequest req, Long userId, String role);

    /** 删除 */
    void delete(Long id, Long userId, String role);

    /** 详情 */
    QuestionVO detail(Long id, Long userId, String role);
}