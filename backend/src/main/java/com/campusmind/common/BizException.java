package com.campusmind.common;

/**
 * 业务异常, code 取 400/401/403/404/500, msg 为中文提示。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
