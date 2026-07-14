package com.edu.course.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.Collections;
import java.util.List;

/**
 * 分页响应包装
 *
 * @param <T> 列表元素类型
 */
@Data
public class PageResult<T> {

    /** 数据列表 */
    private List<T> records;
    /** 总记录数 */
    private long total;
    /** 当前页（1-based） */
    private long current;
    /** 每页大小 */
    private long size;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.records = page.getRecords() == null ? Collections.emptyList() : page.getRecords();
        r.total = page.getTotal();
        r.current = page.getCurrent();
        r.size = page.getSize();
        return r;
    }

    public static <T> PageResult<T> empty() {
        PageResult<T> r = new PageResult<>();
        r.records = Collections.emptyList();
        r.total = 0;
        r.current = 1;
        r.size = 10;
        return r;
    }
}
