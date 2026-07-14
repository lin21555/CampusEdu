package com.edu.course.vo;

import lombok.Data;

/**
 * KPI 指标卡（看板顶部数字）
 */
@Data
public class KpiVO {
    /** 指标名 */
    private String label;
    /** 数值（已格式化字符串） */
    private String value;
    /** 辅助说明（如 "较昨日 +5"） */
    private String extra;
    /** 趋势：UP / DOWN / FLAT */
    private String trend;
}