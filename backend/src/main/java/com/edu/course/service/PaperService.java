package com.edu.course.service;

import com.edu.course.common.PageResult;
import com.edu.course.dto.PaperQuery;
import com.edu.course.dto.PaperSaveRequest;
import com.edu.course.vo.PaperVO;

public interface PaperService {
    /** 分页查询试卷（章节/正式），教师只看自己课程的 */
    PageResult<PaperVO> page(PaperQuery query, Long userId, String role);

    /** 详情（含题目列表） */
    PaperVO detail(String examType, Long id, Long userId, String role);

    /** 新增 / 更新试卷及题目组成 */
    PaperVO save(PaperSaveRequest req, Long userId, String role);

    /** 删除试卷（含题目关系） */
    void delete(String examType, Long id, Long userId, String role);
}