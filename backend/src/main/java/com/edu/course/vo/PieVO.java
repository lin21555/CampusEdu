package com.edu.course.vo;

import lombok.Data;

import java.util.List;

/**
 * ECharts 饼图数据
 */
@Data
public class PieVO {
    private String title;
    private List<PieItem> data;

    @Data
    public static class PieItem {
        private String name;
        private Number value;
    }
}