package com.edu.course.common;

import lombok.Data;

/**
 * 统一响应封装
 * 格式：{ "code": 200, "message": "ok", "data": { } }
 *
 * @param <T> 业务数据类型
 */
@Data
public class Result<T> {

    /** 状态码：200=成功，4xx=客户端错误，5xx=服务端错误，1xxx=业务码 */
    private int code;
    /** 提示信息 */
    private String message;
    /** 业务数据 */
    private T data;

    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.code = 200;
        r.message = "ok";
        r.data = data;
        return r;
    }

    public static <T> Result<T> error(int code, String message) {
        Result<T> r = new Result<>();
        r.code = code;
        r.message = message;
        return r;
    }

    public static <T> Result<T> error(String message) {
        return error(500, message);
    }
}
