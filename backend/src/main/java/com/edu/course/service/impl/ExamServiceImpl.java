package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.BizException;
import com.edu.course.common.PageResult;
import com.edu.course.dto.ExamAnswerItem;
import com.edu.course.dto.ExamSubmitRequest;
import com.edu.course.entity.ChapterExam;
import com.edu.course.entity.Course;
import com.edu.course.entity.ExamQuestion;
import com.edu.course.entity.FormalExam;
import com.edu.course.entity.QuestionBank;
import com.edu.course.entity.StudentCourse;
import com.edu.course.entity.StudentExamAnswer;
import com.edu.course.entity.StudentExamRecord;
import com.edu.course.mapper.ChapterExamMapper;
import com.edu.course.mapper.CourseMapper;
import com.edu.course.mapper.ExamQuestionMapper;
import com.edu.course.mapper.FormalExamMapper;
import com.edu.course.mapper.QuestionBankMapper;
import com.edu.course.mapper.StudentCourseMapper;
import com.edu.course.mapper.StudentExamAnswerMapper;
import com.edu.course.mapper.StudentExamRecordMapper;
import com.edu.course.service.ExamService;
import com.edu.course.vo.ExamAnswerDetailVO;
import com.edu.course.vo.ExamAvailableVO;
import com.edu.course.vo.ExamRecordVO;
import com.edu.course.vo.PaperVO;
import com.edu.course.vo.QuestionVO;
import com.edu.course.vo.WrongQuestionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考试流程
 * - start: 创建一个 ONGOING 的答卷记录
 * - submit: 自动判分（单选/判断精确匹配；多选全部一致；填空包含关键词；简答置 correct=null 等人工批）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExamServiceImpl implements ExamService {

    private final ChapterExamMapper chapterExamMapper;
    private final FormalExamMapper formalExamMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionBankMapper questionMapper;
    private final StudentExamRecordMapper recordMapper;
    private final StudentExamAnswerMapper answerMapper;
    private final StudentCourseMapper studentCourseMapper;
    private final CourseMapper courseMapper;

    @Override
    public List<ExamAvailableVO> available(Long userId) {
        // 1) 找出学生已选课的课程
        List<StudentCourse> scs = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>().eq(StudentCourse::getUserId, userId));
        if (scs.isEmpty()) return new ArrayList<>();
        Set<Long> courseIds = scs.stream().map(StudentCourse::getCourseId).collect(Collectors.toSet());

        // 2) 课程名映射
        Map<Long, String> courseTitleMap = courseMapper.selectBatchIds(courseIds).stream()
                .collect(Collectors.toMap(Course::getId, Course::getTitle));

        // 3) 这些课程的启用试卷
        List<ChapterExam> chapterExams = chapterExamMapper.selectList(
                new LambdaQueryWrapper<ChapterExam>()
                        .in(ChapterExam::getCourseId, courseIds)
                        .eq(ChapterExam::getStatus, 1)
                        .orderByDesc(ChapterExam::getId));
        List<FormalExam> formalExams = formalExamMapper.selectList(
                new LambdaQueryWrapper<FormalExam>()
                        .in(FormalExam::getCourseId, courseIds)
                        .eq(FormalExam::getStatus, 1)
                        .orderByDesc(FormalExam::getId));

        // 4) 学生历史记录
        List<StudentExamRecord> myRecords = recordMapper.selectList(
                new LambdaQueryWrapper<StudentExamRecord>().eq(StudentExamRecord::getUserId, userId));
        Map<String, StudentExamRecord> latestMap = new HashMap<>();
        for (StudentExamRecord r : myRecords) {
            String key = r.getExamType() + ":" + r.getExamId();
            StudentExamRecord prev = latestMap.get(key);
            if (prev == null || prev.getId() < r.getId()) latestMap.put(key, r);
        }

        List<ExamAvailableVO> result = new ArrayList<>();
        for (ChapterExam e : chapterExams) {
            ExamAvailableVO vo = new ExamAvailableVO();
            vo.setId(e.getId());
            vo.setExamType("CHAPTER");
            vo.setCourseId(e.getCourseId());
            vo.setCourseTitle(courseTitleMap.get(e.getCourseId()));
            vo.setTitle(e.getTitle());
            vo.setDurationMin(e.getDurationMin());
            vo.setTotalScore(e.getTotalScore());
            vo.setPassScore(e.getPassScore());
            vo.setStatus(e.getStatus());
            StudentExamRecord r = latestMap.get("CHAPTER:" + e.getId());
            if (r != null) {
                vo.setLatestRecordId(r.getId());
                vo.setLatestStatus(r.getStatus());
                vo.setLatestScore(r.getUserScore());
            }
            result.add(vo);
        }
        for (FormalExam e : formalExams) {
            ExamAvailableVO vo = new ExamAvailableVO();
            vo.setId(e.getId());
            vo.setExamType("FORMAL");
            vo.setCourseId(e.getCourseId());
            vo.setCourseTitle(courseTitleMap.get(e.getCourseId()));
            vo.setTitle(e.getTitle());
            vo.setDurationMin(e.getDurationMin());
            vo.setTotalScore(e.getTotalScore());
            vo.setPassScore(e.getPassScore());
            vo.setStartTime(e.getStartTime());
            vo.setEndTime(e.getEndTime());
            vo.setStatus(e.getStatus());
            StudentExamRecord r = latestMap.get("FORMAL:" + e.getId());
            if (r != null) {
                vo.setLatestRecordId(r.getId());
                vo.setLatestStatus(r.getStatus());
                vo.setLatestScore(r.getUserScore());
            }
            result.add(vo);
        }
        // 课程在前
        result.sort(Comparator.comparing(ExamAvailableVO::getCourseId).reversed());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamRecordVO start(String examType, Long examId, Long userId) {
        examType = examType.toUpperCase();
        if (!"CHAPTER".equals(examType) && !"FORMAL".equals(examType)) {
            throw BizException.badRequest("试卷类型错误");
        }
        Long courseId;
        String title;
        Integer duration;
        Integer totalScore;
        if ("CHAPTER".equals(examType)) {
            ChapterExam e = chapterExamMapper.selectById(examId);
            if (e == null) throw BizException.notFound("考试不存在");
            if (e.getStatus() == null || e.getStatus() != 1) throw BizException.forbidden("该考试未启用");
            courseId = e.getCourseId();
            title = e.getTitle();
            duration = e.getDurationMin();
            totalScore = e.getTotalScore();
        } else {
            FormalExam e = formalExamMapper.selectById(examId);
            if (e == null) throw BizException.notFound("考试不存在");
            if (e.getStatus() == null || e.getStatus() != 1) throw BizException.forbidden("该考试未启用");
            // 校验时间窗口
            LocalDateTime now = LocalDateTime.now();
            if (e.getStartTime() != null && now.isBefore(e.getStartTime())) {
                throw BizException.forbidden("考试未开始");
            }
            if (e.getEndTime() != null && now.isAfter(e.getEndTime())) {
                throw BizException.forbidden("考试已结束");
            }
            courseId = e.getCourseId();
            title = e.getTitle();
            duration = e.getDurationMin();
            totalScore = e.getTotalScore();
        }
        // 校验选课
        Long cnt = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getUserId, userId)
                        .eq(StudentCourse::getCourseId, courseId));
        if (cnt == null || cnt == 0) throw BizException.forbidden("请先选课再参加考试");

        // 是否已有进行中的答卷：有就接着考（重新开始会丢答案），否则新建
        StudentExamRecord ongoing = recordMapper.selectOne(
                new LambdaQueryWrapper<StudentExamRecord>()
                        .eq(StudentExamRecord::getUserId, userId)
                        .eq(StudentExamRecord::getExamType, examType)
                        .eq(StudentExamRecord::getExamId, examId)
                        .eq(StudentExamRecord::getStatus, "ONGOING"));
        if (ongoing != null) return toRecordVO(ongoing, false);

        // 已交卷就允许重考（创建新记录）
        StudentExamRecord r = new StudentExamRecord();
        r.setUserId(userId);
        r.setExamType(examType);
        r.setExamId(examId);
        r.setExamTitle(title);
        r.setStatus("ONGOING");
        r.setTotalScore(totalScore == null ? 0 : totalScore);
        r.setUserScore(0);
        r.setStartTime(LocalDateTime.now());
        r.setCreateTime(LocalDateTime.now());
        r.setUpdateTime(LocalDateTime.now());
        r.setDeleted(0);
        recordMapper.insert(r);
        // 预生成空答卷明细
        List<ExamQuestion> eqs = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamType, examType)
                        .eq(ExamQuestion::getExamId, examId)
                        .orderByAsc(ExamQuestion::getOrderNum));
        for (ExamQuestion eq : eqs) {
            StudentExamAnswer a = new StudentExamAnswer();
            a.setRecordId(r.getId());
            a.setQuestionId(eq.getQuestionId());
            a.setUserAnswer(null);
            a.setCorrect(null);
            a.setScore(0);
            a.setCreateTime(LocalDateTime.now());
            a.setUpdateTime(LocalDateTime.now());
            a.setDeleted(0);
            answerMapper.insert(a);
        }
        log.info("学生 {} 开始考试 {} ({}/{})，题目数 {}", userId, title, examType, examId, eqs.size());
        return toRecordVO(r, false);
    }

    @Override
    public PaperVO getPaperForStudent(String examType, Long recordId, Long userId) {
        examType = examType.toUpperCase();
        StudentExamRecord r = recordMapper.selectById(recordId);
        if (r == null) throw BizException.notFound("答卷不存在");
        if (!r.getUserId().equals(userId)) throw BizException.forbidden("无权查看该答卷");
        // 加载试卷元信息
        PaperVO vo;
        if ("CHAPTER".equals(examType)) {
            ChapterExam e = chapterExamMapper.selectById(r.getExamId());
            if (e == null) throw BizException.notFound("试卷不存在");
            vo = paperToVO(e);
        } else {
            FormalExam e = formalExamMapper.selectById(r.getExamId());
            if (e == null) throw BizException.notFound("试卷不存在");
            vo = paperToVO(e);
        }
        // 加载题目 + 学生自己的答题
        List<ExamQuestion> eqs = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamType, examType)
                        .eq(ExamQuestion::getExamId, r.getExamId())
                        .orderByAsc(ExamQuestion::getOrderNum));
        List<Long> qids = eqs.stream().map(ExamQuestion::getQuestionId).collect(Collectors.toList());
        Map<Long, QuestionBank> qMap = qids.isEmpty() ? new HashMap<>() :
                questionMapper.selectBatchIds(qids).stream().collect(Collectors.toMap(QuestionBank::getId, x -> x));
        List<StudentExamAnswer> myAns = answerMapper.selectList(
                new LambdaQueryWrapper<StudentExamAnswer>().eq(StudentExamAnswer::getRecordId, recordId));
        Map<Long, String> answerMap = new HashMap<>();
        for (StudentExamAnswer a : myAns) answerMap.put(a.getQuestionId(), a.getUserAnswer());

        List<QuestionVO> qs = new ArrayList<>();
        for (ExamQuestion eq : eqs) {
            QuestionBank q = qMap.get(eq.getQuestionId());
            if (q == null) continue;
            QuestionVO qvo = new QuestionVO();
            qvo.setId(q.getId());
            qvo.setType(q.getType());
            qvo.setDifficulty(q.getDifficulty());
            qvo.setStem(q.getStem());
            qvo.setOptions(q.getOptions());
            qvo.setScore(eq.getScore());
            qvo.setAnswer(answerMap.get(q.getId())); // 学生自己的答案（不是正确答案）
            qs.add(qvo);
        }
        vo.setQuestions(qs);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamRecordVO submit(Long recordId, ExamSubmitRequest req, Long userId) {
        StudentExamRecord r = recordMapper.selectById(recordId);
        if (r == null) throw BizException.notFound("答卷不存在");
        if (!r.getUserId().equals(userId)) throw BizException.forbidden("无权提交该答卷");
        if (!"ONGOING".equals(r.getStatus())) {
            throw BizException.badRequest("答卷已提交，不能重复提交");
        }
        Map<Long, String> inputMap = new HashMap<>();
        for (ExamAnswerItem item : req.getAnswers()) inputMap.put(item.getQuestionId(), item.getUserAnswer());

        // 加载题目及正确答案
        List<ExamQuestion> eqs = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamType, r.getExamType())
                        .eq(ExamQuestion::getExamId, r.getExamId())
                        .orderByAsc(ExamQuestion::getOrderNum));
        List<Long> qids = eqs.stream().map(ExamQuestion::getQuestionId).collect(Collectors.toList());
        Map<Long, QuestionBank> qMap = new HashMap<>();
        for (QuestionBank q : questionMapper.selectBatchIds(qids)) qMap.put(q.getId(), q);
        List<StudentExamAnswer> myAns = answerMapper.selectList(
                new LambdaQueryWrapper<StudentExamAnswer>().eq(StudentExamAnswer::getRecordId, recordId));
        Map<Long, StudentExamAnswer> ansMap = new HashMap<>();
        for (StudentExamAnswer a : myAns) ansMap.put(a.getQuestionId(), a);

        int totalUserScore = 0;
        boolean hasEssay = false;
        for (ExamQuestion eq : eqs) {
            QuestionBank q = qMap.get(eq.getQuestionId());
            StudentExamAnswer ans = ansMap.get(eq.getQuestionId());
            if (q == null || ans == null) continue;
            String ua = inputMap.getOrDefault(eq.getQuestionId(), ans.getUserAnswer());
            ans.setUserAnswer(ua);
            int score = 0;
            Integer correct = null;
            if ("ESSAY".equals(q.getType())) {
                correct = null;
                hasEssay = true;
                score = 0;
            } else {
                boolean ok = judge(q.getType(), q.getAnswer(), ua);
                correct = ok ? 1 : 0;
                score = ok ? (eq.getScore() == null ? 1 : eq.getScore()) : 0;
                totalUserScore += score;
            }
            ans.setCorrect(correct);
            ans.setScore(score);
            ans.setUpdateTime(LocalDateTime.now());
            answerMapper.updateById(ans);
        }
        LocalDateTime now = LocalDateTime.now();
        r.setUserScore(totalUserScore);
        r.setSubmitTime(now);
        r.setStatus(hasEssay ? "SUBMITTED" : "GRADED");
        r.setGradeTime(hasEssay ? null : now);
        r.setUpdateTime(now);
        recordMapper.updateById(r);
        log.info("学生 {} 提交答卷 {}，得分 {}/{}", userId, recordId, totalUserScore, r.getTotalScore());
        return toRecordVO(r, true);
    }

    @Override
    public ExamRecordVO myRecord(Long recordId, Long userId) {
        StudentExamRecord r = recordMapper.selectById(recordId);
        if (r == null) throw BizException.notFound("答卷不存在");
        if (!r.getUserId().equals(userId)) throw BizException.forbidden("无权查看该答卷");
        return toRecordVO(r, true);
    }

    @Override
    public PageResult<ExamRecordVO> myRecords(Long current, Long size, Long userId) {
        Page<StudentExamRecord> page = recordMapper.selectPage(
                new Page<>(current, size),
                new LambdaQueryWrapper<StudentExamRecord>()
                        .eq(StudentExamRecord::getUserId, userId)
                        .orderByDesc(StudentExamRecord::getId));
        List<ExamRecordVO> vos = page.getRecords().stream()
                .map(r -> toRecordVO(r, false)).collect(Collectors.toList());
        Page<ExamRecordVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return PageResult.of(voPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamRecordVO grade(Long recordId, List<ExamAnswerItem> grades, Long userId, String role) {
        StudentExamRecord r = recordMapper.selectById(recordId);
        if (r == null) throw BizException.notFound("答卷不存在");
        // 教师只能批改自己课程的答卷
        Long courseId;
        if ("CHAPTER".equals(r.getExamType())) {
            ChapterExam e = chapterExamMapper.selectById(r.getExamId());
            if (e == null) throw BizException.notFound("试卷不存在");
            courseId = e.getCourseId();
        } else {
            FormalExam e = formalExamMapper.selectById(r.getExamId());
            if (e == null) throw BizException.notFound("试卷不存在");
            courseId = e.getCourseId();
        }
        Course c = courseMapper.selectById(courseId);
        if (c == null) throw BizException.notFound("课程不存在");
        if ("TEACHER".equals(role) && !c.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权批改该答卷");
        }

        Map<Long, String> gradeMap = new HashMap<>();
        for (ExamAnswerItem item : grades) gradeMap.put(item.getQuestionId(), item.getUserAnswer());

        List<StudentExamAnswer> ansList = answerMapper.selectList(
                new LambdaQueryWrapper<StudentExamAnswer>().eq(StudentExamAnswer::getRecordId, recordId));
        Map<Long, ExamQuestion> eqMap = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamType, r.getExamType())
                        .eq(ExamQuestion::getExamId, r.getExamId())
        ).stream().collect(Collectors.toMap(ExamQuestion::getQuestionId, x -> x));

        int total = 0;
        for (StudentExamAnswer ans : ansList) {
            ExamQuestion eq = eqMap.get(ans.getQuestionId());
            if (eq == null) continue;
            String scoreStr = gradeMap.get(ans.getQuestionId());
            int score = 0;
            if (scoreStr != null) {
                try { score = Math.max(0, Math.min(eq.getScore() == null ? 0 : eq.getScore(), Integer.parseInt(scoreStr.trim()))); }
                catch (NumberFormatException ignored) {}
            }
            ans.setScore(score);
            ans.setCorrect(score > 0 ? 1 : 0);
            ans.setUpdateTime(LocalDateTime.now());
            answerMapper.updateById(ans);
            total += score;
        }
        r.setUserScore(total);
        r.setStatus("GRADED");
        r.setGradeTime(LocalDateTime.now());
        r.setUpdateTime(LocalDateTime.now());
        recordMapper.updateById(r);
        return toRecordVO(r, true);
    }

    @Override
    public ExamRecordVO teacherViewRecord(Long recordId, Long userId, String role) {
        StudentExamRecord r = recordMapper.selectById(recordId);
        if (r == null) throw BizException.notFound("答卷不存在");
        Long courseId;
        if ("CHAPTER".equals(r.getExamType())) {
            ChapterExam e = chapterExamMapper.selectById(r.getExamId());
            if (e == null) throw BizException.notFound("试卷不存在");
            courseId = e.getCourseId();
        } else {
            FormalExam e = formalExamMapper.selectById(r.getExamId());
            if (e == null) throw BizException.notFound("试卷不存在");
            courseId = e.getCourseId();
        }
        Course c = courseMapper.selectById(courseId);
        if (c == null) throw BizException.notFound("课程不存在");
        if ("TEACHER".equals(role) && !c.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权查看该答卷");
        }
        return toRecordVO(r, true);
    }

    @Override
    public PageResult<ExamRecordVO> classRecords(String examType, Long examId, Long current, Long size, Long userId, String role) {
        examType = examType.toUpperCase();
        Long courseId;
        if ("CHAPTER".equals(examType)) {
            ChapterExam e = chapterExamMapper.selectById(examId);
            if (e == null) throw BizException.notFound("试卷不存在");
            courseId = e.getCourseId();
        } else {
            FormalExam e = formalExamMapper.selectById(examId);
            if (e == null) throw BizException.notFound("试卷不存在");
            courseId = e.getCourseId();
        }
        Course c = courseMapper.selectById(courseId);
        if (c == null) throw BizException.notFound("课程不存在");
        if ("TEACHER".equals(role) && !c.getTeacherId().equals(userId)) {
            throw BizException.forbidden("无权查看该班级成绩");
        }
        Page<StudentExamRecord> page = recordMapper.selectPage(
                new Page<>(current, size),
                new LambdaQueryWrapper<StudentExamRecord>()
                        .eq(StudentExamRecord::getExamType, examType)
                        .eq(StudentExamRecord::getExamId, examId)
                        .orderByDesc(StudentExamRecord::getUserScore));
        List<ExamRecordVO> vos = page.getRecords().stream()
                .map(r -> toRecordVO(r, false)).collect(Collectors.toList());
        Page<ExamRecordVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return PageResult.of(voPage);
    }

    // ========== helpers ==========

    @Override
    public List<WrongQuestionVO> wrongBook(Long userId) {
        // 1) 该学生所有 GRADED / SUBMITTED 答卷
        List<StudentExamRecord> records = recordMapper.selectList(
                new LambdaQueryWrapper<StudentExamRecord>()
                        .eq(StudentExamRecord::getUserId, userId)
                        .in(StudentExamRecord::getStatus, "GRADED", "SUBMITTED")
                        .orderByDesc(StudentExamRecord::getId));
        if (records.isEmpty()) return new ArrayList<>();
        Set<Long> recordIds = records.stream().map(StudentExamRecord::getId).collect(Collectors.toSet());
        // 2) 找出所有答错的题
        List<StudentExamAnswer> wrongAns = answerMapper.selectList(
                new LambdaQueryWrapper<StudentExamAnswer>()
                        .in(StudentExamAnswer::getRecordId, recordIds)
                        .eq(StudentExamAnswer::getCorrect, 0));
        if (wrongAns.isEmpty()) return new ArrayList<>();
        // 3) 关联题目 & 试卷内分值
        Set<Long> qIds = wrongAns.stream().map(StudentExamAnswer::getQuestionId).collect(Collectors.toSet());
        Map<Long, QuestionBank> qMap = questionMapper.selectBatchIds(qIds).stream()
                .collect(Collectors.toMap(QuestionBank::getId, x -> x));
        Map<Long, StudentExamRecord> rMap = records.stream()
                .collect(Collectors.toMap(StudentExamRecord::getId, x -> x));
        // 按 (examType, examId) 聚合 exam_question 的分值（同一题在不同卷可能有不同分值）
        Map<String, List<ExamQuestion>> eqMap = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .in(ExamQuestion::getExamId,
                                records.stream().map(StudentExamRecord::getExamId).collect(Collectors.toSet())))
                .stream().collect(Collectors.groupingBy(eq -> eq.getExamType() + ":" + eq.getExamId()));
        Map<String, Map<Long, ExamQuestion>> eqScoreMap = new HashMap<>();
        for (Map.Entry<String, List<ExamQuestion>> e : eqMap.entrySet()) {
            Map<Long, ExamQuestion> m = new HashMap<>();
            for (ExamQuestion eq : e.getValue()) m.put(eq.getQuestionId(), eq);
            eqScoreMap.put(e.getKey(), m);
        }

        List<WrongQuestionVO> result = new ArrayList<>();
        for (StudentExamAnswer a : wrongAns) {
            StudentExamRecord r = rMap.get(a.getRecordId());
            QuestionBank q = qMap.get(a.getQuestionId());
            if (r == null || q == null) continue;
            String key = r.getExamType() + ":" + r.getExamId();
            ExamQuestion eq = eqScoreMap.getOrDefault(key, new HashMap<>()).get(a.getQuestionId());
            WrongQuestionVO vo = new WrongQuestionVO();
            vo.setRecordId(r.getId());
            vo.setExamType(r.getExamType());
            vo.setExamId(r.getExamId());
            vo.setExamTitle(r.getExamTitle());
            vo.setSubmitTime(r.getSubmitTime());
            vo.setQuestionId(q.getId());
            vo.setType(q.getType());
            vo.setDifficulty(q.getDifficulty());
            vo.setStem(q.getStem());
            vo.setOptions(q.getOptions());
            vo.setUserAnswer(a.getUserAnswer());
            vo.setCorrectAnswer(q.getAnswer());
            vo.setAnalysis(q.getAnalysis());
            vo.setScore(a.getScore());
            vo.setFullScore(eq != null && eq.getScore() != null ? eq.getScore() : q.getScore());
            result.add(vo);
        }
        // 按提交时间倒序
        result.sort((a, b) -> {
            if (a.getSubmitTime() == null) return 1;
            if (b.getSubmitTime() == null) return -1;
            return b.getSubmitTime().compareTo(a.getSubmitTime());
        });
        return result;
    }

    private PaperVO paperToVO(ChapterExam e) {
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
        return vo;
    }

    private PaperVO paperToVO(FormalExam e) {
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
        return vo;
    }

    /** 自动判分 */
    private boolean judge(String type, String answer, String userAnswer) {
        if (answer == null || userAnswer == null) return false;
        String a = answer.trim().toUpperCase();
        String u = userAnswer.trim().toUpperCase();
        switch (type) {
            case "SINGLE":
            case "JUDGE":
                return a.equals(u);
            case "MULTI":
                // 选项字母按字典序排列后比较（避免顺序差异）
                Set<String> aSet = splitLetters(a);
                Set<String> uSet = splitLetters(u);
                return !aSet.isEmpty() && aSet.equals(uSet);
            case "FILL": {
                // 关键词包含：答案用 | 分隔多个关键词，全部命中算对
                String[] keys = answer.split("\\|");
                for (String k : keys) {
                    if (!u.contains(k.trim())) return false;
                }
                return keys.length > 0;
            }
            default:
                return false;
        }
    }

    private Set<String> splitLetters(String s) {
        Set<String> set = new HashSet<>();
        for (char ch : s.toCharArray()) {
            if (Character.isLetter(ch)) set.add(String.valueOf(ch));
        }
        return set;
    }

    private ExamRecordVO toRecordVO(StudentExamRecord r, boolean withAnswers) {
        ExamRecordVO vo = new ExamRecordVO();
        vo.setId(r.getId());
        vo.setUserId(r.getUserId());
        vo.setExamType(r.getExamType());
        vo.setExamId(r.getExamId());
        vo.setExamTitle(r.getExamTitle());
        vo.setStatus(r.getStatus());
        vo.setTotalScore(r.getTotalScore());
        vo.setUserScore(r.getUserScore());
        vo.setStartTime(r.getStartTime());
        vo.setSubmitTime(r.getSubmitTime());
        vo.setGradeTime(r.getGradeTime());
        // 课程 id
        if ("CHAPTER".equals(r.getExamType())) {
            ChapterExam e = chapterExamMapper.selectById(r.getExamId());
            if (e != null) vo.setCourseId(e.getCourseId());
        } else {
            FormalExam e = formalExamMapper.selectById(r.getExamId());
            if (e != null) vo.setCourseId(e.getCourseId());
        }
        if (withAnswers) {
            List<StudentExamAnswer> ansList = answerMapper.selectList(
                    new LambdaQueryWrapper<StudentExamAnswer>().eq(StudentExamAnswer::getRecordId, r.getId()));
            List<Long> qids = ansList.stream().map(StudentExamAnswer::getQuestionId).collect(Collectors.toList());
            Map<Long, QuestionBank> qMap = qids.isEmpty() ? new HashMap<>() :
                    questionMapper.selectBatchIds(qids).stream()
                            .collect(Collectors.toMap(QuestionBank::getId, x -> x));
            Map<Long, ExamQuestion> eqMap = examQuestionMapper.selectList(
                    new LambdaQueryWrapper<ExamQuestion>()
                            .eq(ExamQuestion::getExamType, r.getExamType())
                            .eq(ExamQuestion::getExamId, r.getExamId())
            ).stream().collect(Collectors.toMap(ExamQuestion::getQuestionId, x -> x));
            List<ExamAnswerDetailVO> details = new ArrayList<>();
            for (StudentExamAnswer a : ansList) {
                QuestionBank q = qMap.get(a.getQuestionId());
                ExamQuestion eq = eqMap.get(a.getQuestionId());
                if (q == null) continue;
                ExamAnswerDetailVO d = new ExamAnswerDetailVO();
                d.setQuestionId(a.getQuestionId());
                d.setType(q.getType());
                d.setStem(q.getStem());
                d.setOptions(q.getOptions());
                d.setUserAnswer(a.getUserAnswer());
                d.setCorrectAnswer(q.getAnswer());
                d.setCorrect(a.getCorrect());
                d.setScore(a.getScore());
                d.setFullScore(eq != null && eq.getScore() != null ? eq.getScore() : q.getScore());
                d.setAnalysis(q.getAnalysis());
                details.add(d);
            }
            // 按 orderNum 排序
            details.sort(Comparator.comparing(d -> {
                ExamQuestion eq = eqMap.get(d.getQuestionId());
                return eq != null && eq.getOrderNum() != null ? eq.getOrderNum() : 0;
            }));
            vo.setAnswers(details);
        }
        return vo;
    }
}