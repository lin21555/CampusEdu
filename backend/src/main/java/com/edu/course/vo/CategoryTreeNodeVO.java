package com.edu.course.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 课程分类树节点 VO
 * - 前端 el-tree 直接消费
 * - children 由后端组装好
 */
@Data
public class CategoryTreeNodeVO {

    private Long id;
    private Long parentId;
    private String name;
    private Integer sort;
    private Integer status;
    private List<CategoryTreeNodeVO> children = new ArrayList<>();
}
