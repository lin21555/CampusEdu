package com.edu.course.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 章节树节点 VO
 * - 视频列表挂在叶子章节上
 */
@Data
public class ChapterVO {

    private Long id;
    private Long courseId;
    private Long parentId;
    private String title;
    private Integer sort;
    private List<ChapterVO> children = new ArrayList<>();
}
