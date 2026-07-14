package com.edu.course.common;

import lombok.Getter;

/**
 * 业务异常
 * - 业务代码抛出，GlobalExceptionHandler 统一捕获
 * - code 为 4xx/5xx 或 1xxx 系列业务码
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        super(message);
        this.code = 500;
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    /** 服务器内部错误（500） */
    public static BizException error(String message) {
        return new BizException(500, message);
    }

    public static BizException badRequest(String message) {
        return new BizException(400, message);
    }

    public static BizException unauthorized(String message) {
        return new BizException(401, message);
    }

    public static BizException forbidden(String message) {
        return new BizException(403, message);
    }

    public static BizException notFound(String message) {
        return new BizException(404, message);
    }

    public static BizException conflict(String message) {
        return new BizException(409, message);
    }
}
