package com.edu.course.vo;

import lombok.Data;

import java.util.List;

/**
 * 数据看板整体响应
 * - role: ADMIN / TEACHER / STUDENT
 * - kpis: 顶部 KPI 卡片
 * - lineChart: 折线图（每日学习人数）
 * - barChart: 柱状图（每课程选课 / 分数分布）
 * - pieChart: 饼图（难度 / 状态）
 */
@Data
public class StatOverviewVO {
    /** 角色视角 */
    private String role;
    /** 顶部指标卡 */
    private List<KpiVO> kpis;
    /** 折线图（最近 N 天学习人数） */
    private ChartVO lineChart;
    /** 柱状图 */
    private ChartVO barChart;
    /** 饼图（错题难度分布） */
    private PieVO pieChart;
}