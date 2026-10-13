package com.example.java_weather_system.common.exception;

import com.example.java_weather_system.common.response.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器。
 *
 * <p><b>改造说明</b>：
 * <ul>
 *     <li>返回值统一用 {@link ResponseEntity}，允许动态指定 HTTP 状态码</li>
 *     <li>业务异常的状态码由 {@link BusinessException#getHttpStatus()} 决定</li>
 *     <li>框架异常的状态码按语义映射（404/405/413/403/500 等）</li>
 * </ul>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ==========================================================
    // A. 业务异常
    // ==========================================================

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<?>> handleBusinessException(BusinessException e,
                                                             HttpServletRequest req) {
        log.warn("业务异常: uri={}, code={}, message={}",
                req.getRequestURI(), e.getCode(), e.getMessage());
        return ResponseEntity
                .status(e.getHttpStatus())
                .body(Result.error(e.getCode(), e.getMessage(), e.getData()));
    }

    // ==========================================================
    // B. 参数/请求异常
    // ==========================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<?>> handleValidationException(
            MethodArgumentNotValidException e, HttpServletRequest req) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败: uri={}, {}", req.getRequestURI(), message);
        return badRequest(ResultCode.PARAM_ERROR.getCode(), message);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<?>> handleBindException(
            BindException e, HttpServletRequest req) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("参数绑定失败: uri={}, {}", req.getRequestURI(), message);
        return badRequest(ResultCode.PARAM_ERROR.getCode(), message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<?>> handleConstraintViolation(
            ConstraintViolationException e, HttpServletRequest req) {
        String message = e.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        log.warn("约束校验失败: uri={}, {}", req.getRequestURI(), message);
        return badRequest(ResultCode.PARAM_ERROR.getCode(), message);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Result<?>> handleMissingParam(
            MissingServletRequestParameterException e, HttpServletRequest req) {
        String message = "缺少参数: " + e.getParameterName();
        log.warn("缺少参数: uri={}, {}", req.getRequestURI(), message);
        return badRequest(ResultCode.PARAM_MISSING.getCode(), message);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<?>> handleTypeMismatch(
            MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        String message = String.format("参数 '%s' 类型错误，期望 %s",
                e.getName(),
                e.getRequiredType() != null ? e.getRequiredType().getSimpleName() : "未知");
        log.warn("参数类型错误: uri={}, {}", req.getRequestURI(), message);
        return badRequest(ResultCode.PARAM_TYPE_MISMATCH.getCode(), message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<?>> handleMessageNotReadable(
            HttpMessageNotReadableException e, HttpServletRequest req) {
        log.warn("JSON 解析失败: uri={}, {}", req.getRequestURI(), e.getMessage());
        return badRequest(ResultCode.JSON_PARSE_ERROR.getCode(),
                ResultCode.JSON_PARSE_ERROR.getMessage());
    }

    // ==========================================================
    // C. Web 路由异常
    // ==========================================================

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<?>> handleNoResourceFound(
            NoResourceFoundException e, HttpServletRequest req) {
        String message = "接口不存在: " + req.getMethod() + " " + req.getRequestURI();
        log.warn(message);
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Result.error(ResultCode.INTERFACE_NOT_FOUND.getCode(), message, null));
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<Result<?>> handleNoHandlerFound(
            NoHandlerFoundException e, HttpServletRequest req) {
        String message = "接口不存在: " + req.getMethod() + " " + req.getRequestURI();
        log.warn(message);
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Result.error(ResultCode.INTERFACE_NOT_FOUND.getCode(), message, null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Result<?>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        String message = String.format("请求方法 %s 不支持，支持的方法: %s",
                e.getMethod(), e.getSupportedHttpMethods());
        log.warn("方法不支持: uri={}, {}", req.getRequestURI(), message);
        return ResponseEntity
                .status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(Result.error(ResultCode.METHOD_NOT_ALLOWED.getCode(), message, null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<?>> handleMaxUploadSize(
            MaxUploadSizeExceededException e, HttpServletRequest req) {
        log.warn("上传文件过大: uri={}, {}", req.getRequestURI(), e.getMessage());
        return ResponseEntity
                .status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Result.error(ResultCode.FILE_SIZE_EXCEEDED.getCode(),
                        ResultCode.FILE_SIZE_EXCEEDED.getMessage(), null));
    }

    // ==========================================================
    // D. 安全异常
    // ==========================================================

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result<?>> handleAccessDenied(
            AccessDeniedException e, HttpServletRequest req) {
        log.warn("权限不足: uri={}, {}", req.getRequestURI(), e.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(Result.error(ResultCode.PERMISSION_DENIED.getCode(),
                        ResultCode.PERMISSION_DENIED.getMessage(), null));
    }

    // ==========================================================
    // E. 兜底
    // ==========================================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<?>> handleException(
            Exception e, HttpServletRequest req) {
        log.error("系统异常: uri={}, method={}", req.getRequestURI(), req.getMethod(), e);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.error(ResultCode.SYSTEM_ERROR.getCode(),
                        ResultCode.SYSTEM_ERROR.getMessage(), null));
    }

    // ==========================================================
    // 辅助方法
    // ==========================================================

    private ResponseEntity<Result<?>> badRequest(String code, String message) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Result.error(code, message, null));
    }
}
