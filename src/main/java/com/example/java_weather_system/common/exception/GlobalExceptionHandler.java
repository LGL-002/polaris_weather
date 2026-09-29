package com.example.java_weather_system.common.exception;

import com.example.java_weather_system.common.response.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ResponseStatus;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * 拦截所有 Controller 抛出的异常，统一返回标准 JSON 格式
 */
@Slf4j//日志注解
@RestControllerAdvice
public class GlobalExceptionHandler {
    /**
     * 处理 @Valid 参数校验异常
     * 触发时机：Controller 方法参数加了 @Valid 且校验失败
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.warn("参数校验失败: {}", message);
        return Result.error(ResultCode.PARAM_ERROR.getCode(), message, null);
    }

    /**
     * 处理缺少请求参数
     * 触发时机：required=true 的参数未传递
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<?> handleMissingParam(MissingServletRequestParameterException e) {
        log.warn("缺少请求参数: {}", e.getParameterName());
        return Result.error(ResultCode.PARAM_MISSING.getCode(),
                "缺少参数: " + e.getParameterName(), null);
    }

    /**
     * 处理 JSON 解析失败
     * 触发时机：请求体 JSON 格式错误
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<?> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.error("JSON解析失败: {}", e.getMessage());
        return Result.error(ResultCode.JSON_PARSE_ERROR.getCode(),
                ResultCode.JSON_PARSE_ERROR.getMessage(), null);
    }

    /**
     * 处理请求方法不匹配
     * 触发时机：GET 请求映射到 POST 方法
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<?> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("请求方法不支持: {}", e.getMethod());
        return Result.error(ResultCode.PARAM_ERROR.getCode(),
                "不支持的请求方法: " + e.getMethod(), null);
    }

    /**
     * 处理资源未找到
     * 触发时机：访问不存在的静态资源
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<?> handleNoResourceFound(NoResourceFoundException e) {
        log.warn("资源未找到: {}", e.getResourcePath());
        return Result.error(ResultCode.PARAM_ERROR.getCode(), "参数错误", null);
    }

    /**
     * 处理业务异常（核心）
     * 触发时机：Service 层主动 throw new BusinessException(...)
     */
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage(), e.getData());
    }

    // ==================== 权限异常（新增！） ====================
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleAccessDeniedException(AccessDeniedException e) {
        log.warn("权限不足: {}", e.getMessage());
        return Result.error(ResultCode.PERMISSION_DENIED.getCode(), ResultCode.PERMISSION_DENIED.getMessage(), null);
    }

    /**
     * 上传文件超限
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<?> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件超过大小限制", e);
        return Result.error(ResultCode.FILE_SIZE_EXCEEDED.getCode(),ResultCode.FILE_SIZE_EXCEEDED.getMessage(),null);
    }

    /**
     * 处理未知异常（兜底）
     * 触发时机：所有异常都没被上面的处理器捕获
     */
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error(ResultCode.SYSTEM_ERROR.getCode(),
                ResultCode.SYSTEM_ERROR.getMessage(), null);
    }
}
