package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.BizException;
import com.edu.course.common.PageResult;
import com.edu.course.dto.QuestionQuery;
import com.edu.course.dto.QuestionSaveRequest;
import com.edu.course.entity.Course;
import com.edu.course.entity.QuestionBank;
import com.edu.course.mapper.CourseMapper;
import com.edu.course.mapper.QuestionBankMapper;
import com.edu.course.service.QuestionBankService;
import com.edu.course.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 题库服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionBankServiceImpl implements QuestionBankService {

    private final QuestionBankMapper questionMapper;
    private final CourseMapper courseMapper;

    @Override
    public PageResult<QuestionVO> page(QuestionQuery query, Long userId, String role) {
        LambdaQueryWrapper<QuestionBank> wrapper = new LambdaQueryWrapper<>();
        if (query.getCourseId() != null) wrapper.eq(QuestionBank::getCourseId, query.getCourseId());
        if (query.getChapterId() != null) wrapper.eq(QuestionBank::getChapterId, query.getChapterId());
        if (query.getType() != null && !query.getType().isBlank()) {
            wrapper.eq(QuestionBank::getType, query.getType());
        }
        if (query.getDifficulty() != null) wrapper.eq(QuestionBank::getDifficulty, query.getDifficulty());
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.like(QuestionBank::getStem, query.getKeyword().trim());
        }
        // 教师只看自己课程的题
        if ("TEACHER".equals(role)) {
            wrapper.eq(QuestionBank::getTeacherId, userId);
        }
        wrapper.orderByDesc(QuestionBank::getId);

        Page<QuestionBank> page = questionMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<QuestionVO> vos = page.getRecords().stream()
                .map(this::toVO).collect(Collectors.toList());
        Page<QuestionVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return PageResult.of(voPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionVO save(QuestionSaveRequest req, Long userId, String role) {
        if (userId == null) throw BizException.unauthorized("未登录");
        // 校验课程
        Course c = courseMapper.selectById(req.getCourseId());
        if (c == null) throw BizException.notFound("课程不存在");
        if ("TEACHER".equals(role) && !c.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权为该课程维护题库");
        }
        QuestionBank q = new QuestionBank();
        if (req.getId() != null) {
            QuestionBank exist = questionMapper.selectById(req.getId());
            if (exist == null) throw BizException.notFound("题目不存在");
            if ("TEACHER".equals(role) && !exist.getTeacherId().equals(userId)) {
                throw BizException.forbidden("无权修改该题");
            }
            q.setId(req.getId());
            fillFields(q, req);
            q.setUpdateTime(LocalDateTime.now());
            questionMapper.updateById(q);
        } else {
            fillFields(q, req);
            q.setTeacherId(userId);
            q.setCreateTime(LocalDateTime.now());
            q.setUpdateTime(LocalDateTime.now());
            q.setDeleted(0);
            questionMapper.insert(q);
        }
        return toVO(q);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long userId, String role) {
        QuestionBank exist = questionMapper.selectById(id);
        if (exist == null) throw BizException.notFound("题目不存在");
        if ("TEACHER".equals(role) && !exist.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权删除该题");
        }
        questionMapper.deleteById(id);
    }

    @Override
    public QuestionVO detail(Long id, Long userId, String role) {
        QuestionBank exist = questionMapper.selectById(id);
        if (exist == null) throw BizException.notFound("题目不存在");
        if ("TEACHER".equals(role) && !exist.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权查看该题");
        }
        return toVO(exist);
    }

    private void fillFields(QuestionBank q, QuestionSaveRequest req) {
        q.setCourseId(req.getCourseId());
        q.setChapterId(req.getChapterId());
        q.setType(req.getType());
        q.setDifficulty(req.getDifficulty() == null ? 1 : req.getDifficulty());
        q.setStem(req.getStem());
        q.setOptions(req.getOptions());
        q.setAnswer(req.getAnswer());
        q.setAnalysis(req.getAnalysis());
        q.setScore(req.getScore() == null ? 1 : req.getScore());
    }

    private QuestionVO toVO(QuestionBank q) {
        QuestionVO vo = new QuestionVO();
        vo.setId(q.getId());
        vo.setTeacherId(q.getTeacherId());
        vo.setCourseId(q.getCourseId());
        vo.setChapterId(q.getChapterId());
        vo.setType(q.getType());
        vo.setDifficulty(q.getDifficulty());
        vo.setStem(q.getStem());
        vo.setOptions(q.getOptions());
        vo.setAnswer(q.getAnswer());
        vo.setAnalysis(q.getAnalysis());
        vo.setScore(q.getScore());
        vo.setCreateTime(q.getCreateTime());
        return vo;
    }
}