package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.BizException;
import com.edu.course.common.PageResult;
import com.edu.course.dto.PaperQuery;
import com.edu.course.dto.PaperSaveRequest;
import com.edu.course.entity.ChapterExam;
import com.edu.course.entity.Course;
import com.edu.course.entity.ExamQuestion;
import com.edu.course.entity.FormalExam;
import com.edu.course.entity.QuestionBank;
import com.edu.course.mapper.ChapterExamMapper;
import com.edu.course.mapper.CourseMapper;
import com.edu.course.mapper.ExamQuestionMapper;
import com.edu.course.mapper.FormalExamMapper;
import com.edu.course.mapper.QuestionBankMapper;
import com.edu.course.service.PaperService;
import com.edu.course.vo.PaperVO;
import com.edu.course.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 试卷服务实现
 * - 章节测试 chapter_exam / 正式考试 formal_exam
 * - 两类试卷统一接口，通过 examType 区分
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaperServiceImpl implements PaperService {

    private final ChapterExamMapper chapterExamMapper;
    private final FormalExamMapper formalExamMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionBankMapper questionMapper;
    private final CourseMapper courseMapper;

    @Override
    public PageResult<PaperVO> page(PaperQuery query, Long userId, String role) {
        Long current = query.getCurrent();
        Long size = query.getSize();
        Long courseId = query.getCourseId();
        String keyword = query.getKeyword();

        if (courseId != null) {
            Course c = courseMapper.selectById(courseId);
            if (c == null) throw BizException.notFound("课程不存在");
            if ("TEACHER".equals(role) && !c.getTeacherId().equals(userId)) {
                throw BizException.forbidden("无权查看该课程的试卷");
            }
        }

        // 根据 examType 选择表
        boolean wantChapter = query.getExamType() == null || "CHAPTER".equalsIgnoreCase(query.getExamType());
        boolean wantFormal = query.getExamType() == null || "FORMAL".equalsIgnoreCase(query.getExamType());

        List<PaperVO> all = new ArrayList<>();
        long total = 0;

        if (wantChapter) {
            LambdaQueryWrapper<ChapterExam> w = new LambdaQueryWrapper<>();
            if (courseId != null) w.eq(ChapterExam::getCourseId, courseId);
            if (query.getChapterId() != null) w.eq(ChapterExam::getChapterId, query.getChapterId());
            if (keyword != null && !keyword.isBlank()) w.like(ChapterExam::getTitle, keyword.trim());
            w.orderByDesc(ChapterExam::getId);
            List<ChapterExam> rows = chapterExamMapper.selectList(w);
            for (ChapterExam e : rows) all.add(toPaperVO(e));
            total += rows.size();
        }
        if (wantFormal) {
            LambdaQueryWrapper<FormalExam> w = new LambdaQueryWrapper<>();
            if (courseId != null) w.eq(FormalExam::getCourseId, courseId);
            if (keyword != null && !keyword.isBlank()) w.like(FormalExam::getTitle, keyword.trim());
            w.orderByDesc(FormalExam::getId);
            List<FormalExam> rows = formalExamMapper.selectList(w);
            for (FormalExam e : rows) all.add(toPaperVO(e));
            total += rows.size();
        }
        // 内存分页
        int from = (int) Math.max(0, (current - 1) * size);
        int to = Math.min(all.size(), from + size.intValue());
        List<PaperVO> pageList = from < all.size() ? all.subList(from, to) : new ArrayList<>();
        // 教师仅看自己课程：再次过滤（courseId 为空时）
        if ("TEACHER".equals(role) && courseId == null) {
            Set<Long> myCourses = courseMapper.selectList(
                    new LambdaQueryWrapper<Course>().eq(Course::getTeacherId, userId)
            ).stream().map(Course::getId).collect(Collectors.toSet());
            pageList = pageList.stream().filter(p -> myCourses.contains(p.getCourseId())).collect(Collectors.toList());
            total = pageList.size();
        }

        Page<PaperVO> voPage = new Page<>(current, size, total);
        voPage.setRecords(pageList);
        return PageResult.of(voPage);
    }

    @Override
    public PaperVO detail(String examType, Long id, Long userId, String role) {
        PaperVO vo;
        if ("CHAPTER".equalsIgnoreCase(examType)) {
            ChapterExam e = chapterExamMapper.selectById(id);
            if (e == null) throw BizException.notFound("试卷不存在");
            checkCourseAccess(e.getCourseId(), userId, role);
            vo = toPaperVO(e);
        } else if ("FORMAL".equalsIgnoreCase(examType)) {
            FormalExam e = formalExamMapper.selectById(id);
            if (e == null) throw BizException.notFound("试卷不存在");
            checkCourseAccess(e.getCourseId(), userId, role);
            vo = toPaperVO(e);
        } else {
            throw BizException.badRequest("试卷类型必须是 CHAPTER 或 FORMAL");
        }
        // 加载题目列表（教师编辑时给全部信息，学生答卷时给无答案信息）
        vo.setQuestions(loadQuestions(vo.getExamType(), vo.getId(), "STUDENT".equals(role)));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaperVO save(PaperSaveRequest req, Long userId, String role) {
        if (userId == null) throw BizException.unauthorized("未登录");
        Course c = courseMapper.selectById(req.getCourseId());
        if (c == null) throw BizException.notFound("课程不存在");
        if ("TEACHER".equals(role) && !c.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权管理该课程的试卷");
        }
        String examType = req.getExamType().toUpperCase();
        if (!"CHAPTER".equals(examType) && !"FORMAL".equals(examType)) {
            throw BizException.badRequest("试卷类型必须是 CHAPTER 或 FORMAL");
        }
        if ("CHAPTER".equals(examType) && req.getChapterId() == null) {
            throw BizException.badRequest("章节测试必须指定 chapterId");
        }
        // 计算总分：若未指定，则按所选题目 score 之和
        int totalScore = req.getTotalScore() != null ? req.getTotalScore() : 0;
        if (req.getQuestionIds() != null && !req.getQuestionIds().isEmpty()) {
            List<QuestionBank> qs = questionMapper.selectBatchIds(req.getQuestionIds());
            int sum = qs.stream().mapToInt(q -> q.getScore() == null ? 1 : q.getScore()).sum();
            if (req.getTotalScore() == null) totalScore = sum;
        }
        LocalDateTime now = LocalDateTime.now();
        Long paperId;
        if ("CHAPTER".equals(examType)) {
            ChapterExam e = new ChapterExam();
            e.setId(req.getId());
            e.setCourseId(req.getCourseId());
            e.setChapterId(req.getChapterId());
            e.setTitle(req.getTitle());
            e.setDurationMin(req.getDurationMin() == null ? 30 : req.getDurationMin());
            e.setTotalScore(totalScore);
            e.setPassScore(req.getPassScore() == null ? 60 : req.getPassScore());
            e.setStatus(req.getStatus() == null ? 1 : req.getStatus());
            if (req.getId() != null) {
                ChapterExam exist = chapterExamMapper.selectById(req.getId());
                if (exist == null) throw BizException.notFound("试卷不存在");
                e.setUpdateTime(now);
                chapterExamMapper.updateById(e);
                paperId = req.getId();
            } else {
                e.setCreateTime(now);
                e.setUpdateTime(now);
                e.setDeleted(0);
                chapterExamMapper.insert(e);
                paperId = e.getId();
            }
        } else {
            FormalExam e = new FormalExam();
            e.setId(req.getId());
            e.setCourseId(req.getCourseId());
            e.setTitle(req.getTitle());
            e.setDurationMin(req.getDurationMin() == null ? 120 : req.getDurationMin());
            e.setTotalScore(totalScore);
            e.setPassScore(req.getPassScore() == null ? 60 : req.getPassScore());
            e.setStartTime(req.getStartTime());
            e.setEndTime(req.getEndTime());
            e.setStatus(req.getStatus() == null ? 1 : req.getStatus());
            if (req.getId() != null) {
                FormalExam exist = formalExamMapper.selectById(req.getId());
                if (exist == null) throw BizException.notFound("试卷不存在");
                e.setUpdateTime(now);
                formalExamMapper.updateById(e);
                paperId = req.getId();
            } else {
                e.setCreateTime(now);
                e.setUpdateTime(now);
                e.setDeleted(0);
                formalExamMapper.insert(e);
                paperId = e.getId();
            }
        }

        // 重写题目组成
        examQuestionMapper.delete(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamType, examType)
                        .eq(ExamQuestion::getExamId, paperId));
        if (req.getQuestionIds() != null) {
            int order = 0;
            List<QuestionBank> qs = questionMapper.selectBatchIds(req.getQuestionIds());
            Map<Long, QuestionBank> map = new HashMap<>();
            for (QuestionBank q : qs) map.put(q.getId(), q);
            for (Long qid : req.getQuestionIds()) {
                QuestionBank q = map.get(qid);
                if (q == null) continue;
                ExamQuestion eq = new ExamQuestion();
                eq.setExamType(examType);
                eq.setExamId(paperId);
                eq.setQuestionId(qid);
                eq.setScore(q.getScore() == null ? 1 : q.getScore());
                eq.setOrderNum(order++);
                eq.setCreateTime(now);
                eq.setUpdateTime(now);
                eq.setDeleted(0);
                examQuestionMapper.insert(eq);
            }
        }
        // 更新总分（如果有题目变化）
        if ("CHAPTER".equals(examType)) {
            ChapterExam upd = new ChapterExam();
            upd.setId(paperId);
            upd.setTotalScore(totalScore);
            upd.setUpdateTime(now);
            chapterExamMapper.updateById(upd);
        } else {
            FormalExam upd = new FormalExam();
            upd.setId(paperId);
            upd.setTotalScore(totalScore);
            upd.setUpdateTime(now);
            formalExamMapper.updateById(upd);
        }

        return detail(examType, paperId, userId, role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String examType, Long id, Long userId, String role) {
        examType = examType.toUpperCase();
        if ("CHAPTER".equals(examType)) {
            ChapterExam e = chapterExamMapper.selectById(id);
            if (e == null) throw BizException.notFound("试卷不存在");
            checkCourseAccess(e.getCourseId(), userId, role);
            examQuestionMapper.delete(
                    new LambdaQueryWrapper<ExamQuestion>()
                            .eq(ExamQuestion::getExamType, examType)
                            .eq(ExamQuestion::getExamId, id));
            chapterExamMapper.deleteById(id);
        } else {
            FormalExam e = formalExamMapper.selectById(id);
            if (e == null) throw BizException.notFound("试卷不存在");
            checkCourseAccess(e.getCourseId(), userId, role);
            examQuestionMapper.delete(
                    new LambdaQueryWrapper<ExamQuestion>()
                            .eq(ExamQuestion::getExamType, examType)
                            .eq(ExamQuestion::getExamId, id));
            formalExamMapper.deleteById(id);
        }
    }

    // ========== helpers ==========

    private void checkCourseAccess(Long courseId, Long userId, String role) {
        if ("ADMIN".equals(role)) return;
        Course c = courseMapper.selectById(courseId);
        if (c == null) throw BizException.notFound("课程不存在");
        if ("TEACHER".equals(role) && !c.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权访问该课程的试卷");
        }
    }

    private PaperVO toPaperVO(ChapterExam e) {
        PaperVO vo = new PaperVO();
        vo.setId(e.getId());
        vo.setExamType("CHAPTER");
        vo.setCourseId(e.getCourseId());
        vo.setChapterId(e.getChapterId());
        vo.setTitle(e.getTitle());
        vo.setDurationMin(e.getDurationMin());
        vo.setTotalScore(e.getTotalScore());
        vo.setPassScore(e.getPassScore());
        vo.setStatus(e.getStatus());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    private PaperVO toPaperVO(FormalExam e) {
        PaperVO vo = new PaperVO();
        vo.setId(e.getId());
        vo.setExamType("FORMAL");
        vo.setCourseId(e.getCourseId());
        vo.setTitle(e.getTitle());
        vo.setDurationMin(e.getDurationMin());
        vo.setTotalScore(e.getTotalScore());
        vo.setPassScore(e.getPassScore());
        vo.setStartTime(e.getStartTime());
        vo.setEndTime(e.getEndTime());
        vo.setStatus(e.getStatus());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    /** 加载试卷包含的题目；学生模式下隐藏答案/解析 */
    private List<QuestionVO> loadQuestions(String examType, Long examId, boolean isStudent) {
        List<ExamQuestion> eqs = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamType, examType)
                        .eq(ExamQuestion::getExamId, examId)
                        .orderByAsc(ExamQuestion::getOrderNum));
        if (eqs.isEmpty()) return new ArrayList<>();
        List<Long> qids = eqs.stream().map(ExamQuestion::getQuestionId).collect(Collectors.toList());
        Map<Long, QuestionBank> map = questionMapper.selectBatchIds(qids).stream()
                .collect(Collectors.toMap(QuestionBank::getId, q -> q));
        List<QuestionVO> vos = new ArrayList<>();
        for (ExamQuestion eq : eqs) {
            QuestionBank q = map.get(eq.getQuestionId());
            if (q == null) continue;
            QuestionVO vo = new QuestionVO();
            vo.setId(q.getId());
            vo.setType(q.getType());
            vo.setDifficulty(q.getDifficulty());
            vo.setStem(q.getStem());
            vo.setOptions(q.getOptions());
            vo.setScore(eq.getScore() != null ? eq.getScore() : q.getScore());
            if (!isStudent) {
                vo.setAnswer(q.getAnswer());
                vo.setAnalysis(q.getAnalysis());
                vo.setCourseId(q.getCourseId());
                vo.setTeacherId(q.getTeacherId());
                vo.setCreateTime(q.getCreateTime());
            }
            vos.add(vo);
        }
        return vos;
    }
}