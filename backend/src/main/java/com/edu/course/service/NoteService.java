package com.edu.course.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.PageResult;
import com.edu.course.dto.NoteQuery;
import com.edu.course.dto.NoteSaveRequest;
import com.edu.course.vo.NoteVO;

/**
 * 笔记服务
 */
public interface NoteService {
    /** 新增或更新 */
    NoteVO save(NoteSaveRequest req, Long userId);

    /** 删除（仅本人） */
    void delete(Long id, Long userId);

    /** 详情 */
    NoteVO detail(Long id, Long userId);

    /** 分页查询（按课程/视频/关键词） */
    PageResult<NoteVO> page(NoteQuery query, Long userId);
}