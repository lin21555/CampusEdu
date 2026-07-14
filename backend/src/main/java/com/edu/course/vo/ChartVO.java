package com.edu.course.vo;

import lombok.Data;

import java.util.List;

/**
 * ECharts 通用图表数据
 * - xAxis: 类目轴（横轴）
 * - series: 一条/多条数据序列
 */
@Data
public class ChartVO {
    /** 标题 */
    private String title;
    /** X 轴类目 */
    private List<String> xAxis;
    /** 数据序列 */
    private List<ChartSeries> series;

    @Data
    public static class ChartSeries {
        private String name;
        private List<Number> data;
    }
}