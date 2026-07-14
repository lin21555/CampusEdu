package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edu.course.entity.StudentCourse;
import com.edu.course.entity.StudentExamRecord;
import com.edu.course.mapper.StudentCourseMapper;
import com.edu.course.mapper.StudentExamAnswerMapper;
import com.edu.course.mapper.StudentExamRecordMapper;
import com.edu.course.mapper.StudyProgressMapper;
import com.edu.course.service.StatService;
import com.edu.course.vo.ChartVO;
import com.edu.course.vo.KpiVO;
import com.edu.course.vo.PieVO;
import com.edu.course.vo.StatOverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 数据看板服务
 * - ADMIN 视角：全平台数据
 * - TEACHER 视角：自己教的课程相关数据
 * - STUDENT 视角：个人学习数据
 */
@Service
@RequiredArgsConstructor
public class StatServiceImpl implements StatService {

    private final StudentCourseMapper studentCourseMapper;
    private final StudyProgressMapper studyProgressMapper;
    private final StudentExamRecordMapper examRecordMapper;
    private final StudentExamAnswerMapper examAnswerMapper;

    @Override
    public StatOverviewVO overview(Long userId, String role, Integer days) {
        int n = (days == null || days <= 0) ? 7 : Math.min(days, 30);
        if ("TEACHER".equals(role)) return teacherOverview(userId, n);
        if ("STUDENT".equals(role)) return studentOverview(userId, n);
        return adminOverview(userId, n);
    }

    // ========== ADMIN ==========
    private StatOverviewVO adminOverview(Long userId, int days) {
        StatOverviewVO vo = new StatOverviewVO();
        vo.setRole("ADMIN");

        // KPI
        List<KpiVO> kpis = new ArrayList<>();
        kpis.add(kpi("总选课数", studentCourseMapper.countEnrollments(null)));
        kpis.add(kpi("完成选课", studentCourseMapper.countFinishedEnrollments(null)));
        kpis.add(kpi("总答卷数", examRecordMapper.countRecords(null)));
        kpis.add(kpi("平均分", avgToString(examRecordMapper.avgScore(null))));
        vo.setKpis(kpis);

        // Line: 每日学习人数（全平台）
        vo.setLineChart(buildLineChart("每日学习人数",
                studyProgressMapper.dailyActiveLearners(null, null, days), days));

        // Bar: 每门课程选课数
        vo.setBarChart(buildEnrollmentBar(studentCourseMapper.enrollmentsPerCourse(null)));

        // Pie: 错题难度分布
        vo.setPieChart(buildWrongPie(examAnswerMapper.wrongByDifficulty(null)));

        return vo;
    }

    // ========== TEACHER ==========
    private StatOverviewVO teacherOverview(Long teacherId, int days) {
        StatOverviewVO vo = new StatOverviewVO();
        vo.setRole("TEACHER");

        List<KpiVO> kpis = new ArrayList<>();
        Long enrollments = studentCourseMapper.countEnrollments(teacherId);
        Long finished = studentCourseMapper.countFinishedEnrollments(teacherId);
        kpis.add(kpi("我的课程选课", enrollments));
        kpis.add(kpi("完课率", rateToString(finished, enrollments)));
        kpis.add(kpi("课程答卷数", examRecordMapper.countRecords(null))); // 全平台答卷（教师视角简化用总数）
        kpis.add(kpi("平台平均分", avgToString(examRecordMapper.avgScore(null))));
        vo.setKpis(kpis);

        // Line: 我的课程每日学习人数
        vo.setLineChart(buildLineChart("我的课程每日活跃学习",
                studyProgressMapper.dailyActiveLearners(teacherId, null, days), days));

        // Bar: 我的课程每门选课数
        vo.setBarChart(buildEnrollmentBar(studentCourseMapper.enrollmentsPerCourse(teacherId)));

        // Pie: 我的课程错题难度分布
        vo.setPieChart(buildWrongPie(examAnswerMapper.wrongByDifficulty(null)));

        return vo;
    }

    // ========== STUDENT ==========
    private StatOverviewVO studentOverview(Long studentId, int days) {
        StatOverviewVO vo = new StatOverviewVO();
        vo.setRole("STUDENT");

        List<KpiVO> kpis = new ArrayList<>();
        Long enrollments = studentCourseMapper.countEnrollments(null);
        Long myEnrollments = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>().eq(StudentCourse::getUserId, studentId));
        Long myFinished = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getUserId, studentId)
                        .eq(StudentCourse::getFinished, 1));
        Long myRecords = examRecordMapper.countRecords(studentId);
        Double myAvg = examRecordMapper.avgScore(studentId);

        kpis.add(kpi("我的选课", myEnrollments));
        kpis.add(kpi("完课数", myFinished));
        kpis.add(kpi("我的答卷", myRecords));
        kpis.add(kpi("我的平均分", avgToString(myAvg)));
        vo.setKpis(kpis);

        // Line: 我的学习每日活跃
        vo.setLineChart(buildLineChart("我的每日学习",
                studyProgressMapper.dailyActiveLearners(null, studentId, days), days));

        // Bar: 我的分数分布
        vo.setBarChart(buildScoreBar(examRecordMapper.scoreDistribution(studentId)));

        // Pie: 我的错题难度
        vo.setPieChart(buildWrongPie(examAnswerMapper.wrongByDifficulty(studentId)));

        return vo;
    }

    // ========== helpers ==========

    private KpiVO kpi(String label, Long value) {
        KpiVO v = new KpiVO();
        v.setLabel(label);
        v.setValue(value == null ? "0" : String.valueOf(value));
        v.setTrend("FLAT");
        return v;
    }

    private KpiVO kpi(String label, String value) {
        KpiVO v = new KpiVO();
        v.setLabel(label);
        v.setValue(value == null ? "0" : value);
        v.setTrend("FLAT");
        return v;
    }

    private String avgToString(Double v) {
        if (v == null) return "0";
        return new BigDecimal(v).setScale(1, RoundingMode.HALF_UP).toPlainString();
    }

    private String rateToString(Long part, Long total) {
        if (total == null || total == 0) return "0%";
        double r = (part == null ? 0 : part) * 100.0 / total;
        return new BigDecimal(r).setScale(1, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    /** 把 [{day, cnt}] 补齐 days 天，缺失填 0 */
    private ChartVO buildLineChart(String title, List<Map<String, Object>> rows, int days) {
        ChartVO chart = new ChartVO();
        chart.setTitle(title);
        List<String> x = new ArrayList<>();
        ChartVO.ChartSeries s = new ChartVO.ChartSeries();
        s.setName("人数");
        List<Number> data = new ArrayList<>();
        Map<String, Long> map = new HashMap<>();
        if (rows != null) {
            for (Map<String, Object> r : rows) {
                map.put(String.valueOf(r.get("day")), toLong(r.get("cnt")));
            }
        }
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            String key = d.toString();
            x.add(d.format(fmt));
            data.add(map.getOrDefault(key, 0L));
        }
        chart.setXAxis(x);
        s.setData(data);
        chart.setSeries(Collections.singletonList(s));
        return chart;
    }

    /** [{title, cnt}] -> 柱状图 */
    private ChartVO buildEnrollmentBar(List<Map<String, Object>> rows) {
        ChartVO chart = new ChartVO();
        chart.setTitle("课程选课数 TOP10");
        List<String> x = new ArrayList<>();
        ChartVO.ChartSeries s = new ChartVO.ChartSeries();
        s.setName("选课数");
        List<Number> data = new ArrayList<>();
        if (rows != null) {
            for (Map<String, Object> r : rows) {
                String title = (String) r.get("title");
                x.add(title == null ? ("#" + r.get("course_id")) :
                        (title.length() > 12 ? title.substring(0, 12) + "…" : title));
                data.add(toLong(r.get("cnt")));
            }
        }
        chart.setXAxis(x);
        s.setData(data);
        chart.setSeries(Collections.singletonList(s));
        return chart;
    }

    /** [{s90,s80,s70,s60,s0}] -> 分数分布柱状图 */
    private ChartVO buildScoreBar(Map<String, Object> row) {
        ChartVO chart = new ChartVO();
        chart.setTitle("分数段分布");
        chart.setXAxis(Arrays.asList("90-100", "80-89", "70-79", "60-69", "<60"));
        ChartVO.ChartSeries s = new ChartVO.ChartSeries();
        s.setName("答卷数");
        List<Number> data = new ArrayList<>();
        if (row != null) {
            data.add(toLong(row.get("s90")));
            data.add(toLong(row.get("s80")));
            data.add(toLong(row.get("s70")));
            data.add(toLong(row.get("s60")));
            data.add(toLong(row.get("s0")));
        }
        s.setData(data);
        chart.setSeries(Collections.singletonList(s));
        return chart;
    }

    /** [{difficulty, cnt}] -> 饼图 */
    private PieVO buildWrongPie(List<Map<String, Object>> rows) {
        PieVO pie = new PieVO();
        pie.setTitle("错题难度分布");
        List<PieVO.PieItem> data = new ArrayList<>();
        long total = 0;
        if (rows != null) {
            for (Map<String, Object> r : rows) {
                long cnt = toLong(r.get("cnt"));
                total += cnt;
                PieVO.PieItem item = new PieVO.PieItem();
                int diff = toLong(r.get("difficulty")).intValue();
                item.setName(diff == 1 ? "易" : (diff == 2 ? "中" : "难"));
                item.setValue(cnt);
                data.add(item);
            }
        }
        if (total == 0) {
            // 占位避免前端无数据
            PieVO.PieItem item = new PieVO.PieItem();
            item.setName("暂无数据");
            item.setValue(1);
            data.add(item);
        }
        pie.setData(data);
        return pie;
    }

    private Long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number) return ((Number) o).longValue();
        try {
            return Long.parseLong(o.toString());
        } catch (Exception e) {
            return 0L;
        }
    }
}