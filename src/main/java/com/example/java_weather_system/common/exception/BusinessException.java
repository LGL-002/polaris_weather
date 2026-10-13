package com.example.java_weather_system.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 业务异常。
 *
 * <p><b>设计约束</b>：构造器只接受 4 种参数组合，避免 {@code null}
 * 在 {@code Object} 和 {@code String} 之间的重载歧义。
 *
 * <p>自定义消息用静态工厂 {@link #withMessage} / {@link #withMessageAndStatus}，
 * 从方法名上一眼区分。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final String code;
    private final Object data;
    private final HttpStatus httpStatus;

    // ==========================================================
    // 构造器（4 个，无歧义）
    // ==========================================================

    /** 默认 400，使用 ResultCode 自带的 message */
    public BusinessException(ResultCode resultCode) {
        this(resultCode, null, HttpStatus.BAD_REQUEST);
    }

    /** 默认 400，携带 data 返回给前端 */
    public BusinessException(ResultCode resultCode, Object data) {
        this(resultCode, data, HttpStatus.BAD_REQUEST);
    }

    /** 指定 HTTP 状态码，使用 ResultCode 自带 message */
    public BusinessException(ResultCode resultCode, HttpStatus httpStatus) {
        this(resultCode, null, httpStatus);
    }

    /** 完整版：data + 状态码 */
    public BusinessException(ResultCode resultCode, Object data, HttpStatus httpStatus) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
        this.data = data;
        this.httpStatus = httpStatus;
    }

    // ==========================================================
    // 静态工厂：自定义 message（覆盖 ResultCode 默认值）
    // ==========================================================

    /**
     * 自定义消息，默认 400。
     *
     * <p>用法：{@code throw BusinessException.withMessage(RC, "id 不能为空");}
     */
    public static BusinessException withMessage(ResultCode resultCode, String customMessage) {
        return new BusinessException(resultCode, customMessage, HttpStatus.BAD_REQUEST, true);
    }

    /**
     * 自定义消息 + 指定状态码。
     */
    public static BusinessException withMessageAndStatus(ResultCode resultCode,
                                                         String customMessage,
                                                         HttpStatus httpStatus) {
        return new BusinessException(resultCode, customMessage, httpStatus, true);
    }

    /**
     * 私有构造器：专门给静态工厂用。
     *
     * <p>最后一个 {@code boolean ignored} 只是为了让签名和公开构造器区分开，
     * 避免编译器把 {@code String} 也当作 {@code Object} 匹配。
     */
    private BusinessException(ResultCode resultCode, String customMessage,
                              HttpStatus httpStatus, boolean ignored) {
        super(customMessage);
        this.code = resultCode.getCode();
        this.data = null;
        this.httpStatus = httpStatus;
    }
}
