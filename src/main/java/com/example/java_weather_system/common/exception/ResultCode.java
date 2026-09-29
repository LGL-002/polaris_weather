package com.example.java_weather_system.common.exception;

import lombok.Getter;

/**
 * 统一响应状态码
 * <p>
 * 编码规则：5位数字
 * - 第1~2位：模块编号（00=公共，10=系统，20=认证，30=参数，40=用户，50=区域，60=气象，70=文件）
 * - 第3~5位：模块内具体错误编号（001~999）
 * <p>
 * 示例：40001 → 模块40(用户)，错误001(用户名已存在)
 */
@Getter
public enum ResultCode {

    // ==================== 公共成功码（00xxx）====================
    /** 操作成功 */
    SUCCESS("00000", "操作成功"),
    /** 创建成功 */
    CREATED("00001", "创建成功"),
    /** 更新成功 */
    UPDATED("00002", "更新成功"),
    /** 删除成功 */
    DELETED("00003", "删除成功"),
    /** 操作成功但无数据 */
    SUCCESS_NO_CONTENT("00004", "操作成功，无返回数据"),
    /** 操作失败 */
    ERROR("00005", "操作失败"),

    // ==================== 系统级错误（10xxx）====================
    /** 系统内部错误 */
    SYSTEM_ERROR("10001", "系统内部错误，请稍后重试"),
    /** 系统繁忙 */
    SYSTEM_BUSY("10002", "系统繁忙，请稍后重试"),
    /** 服务降级 */
    SERVICE_DEGRADED("10003", "服务降级，部分功能不可用"),
    /** 远程调用失败 */
    RPC_ERROR("10004", "远程服务调用失败"),
    /** 数据库异常 */
    DB_ERROR("10005", "数据库操作异常"),
    /** 缓存异常 */
    CACHE_ERROR("10006", "缓存操作异常"),
    /** 接口不存在 */
    INTERFACE_ERROR("10007","接口不存在"),
    /** 未知异常 */
    UNKNOWN_ERROR("10999", "未知异常，请联系管理员"),

    // ==================== 认证与授权错误（20xxx）====================
    /** 未登录 */
    UNAUTHORIZED("20001", "暂未登录或登录已过期"),
    /** token 无效 */
    TOKEN_INVALID("20002", "token无效"),
    /** token 已过期 */
    TOKEN_EXPIRED("20003", "token已过期，请重新登录"),
    /** token 已被加入黑名单 */
    TOKEN_BLOCKED("20004", "登录已失效，请重新登录"),
    /** token 被禁止访问 */
    TOKEN_ACCESS_FORBIDDEN("20005", "账号已被限制访问"),
    /** 无权限访问 */
    FORBIDDEN("20006", "无权限访问该资源"),
    /** 权限不足 */
    PERMISSION_DENIED("20007", "权限不足，需要管理员权限"),
    /** 账号被禁用 */
    ACCOUNT_DISABLED("20008", "账号已被禁用，请联系管理员"),
    /** 登录失败 */
    LOGIN_FAILED("20009", "用户名或密码错误"),
    /** 重复登录 */
    ALREADY_LOGIN("20010", "请勿重复登录"),
    /** token生成失败 */
    TOKEN_GENERATE_FAILED("20011", "token生成失败"),
    /** 访问未授权 */
    ACCESS_UNAUTHORIZED("20012", "访问未授权"),
    /** 软删除不能是自己 */
    SOFT_DELETE_SELF("20013", "软删除不能是自己"),

    // ==================== 参数校验错误（30xxx）====================
    /** 参数错误 */
    PARAM_ERROR("30001", "参数错误"),
    /** 缺少必要参数 */
    PARAM_MISSING("30002", "缺少必要参数"),
    /** 参数格式不正确 */
    PARAM_INVALID("30003", "参数格式不正确"),
    /** 参数类型不匹配 */
    PARAM_TYPE_MISMATCH("30004", "参数类型不匹配"),
    /** 参数值超出范围 */
    PARAM_OUT_OF_RANGE("30005", "参数值超出允许范围"),
    /** 参数为空 */
    PARAM_NULL("30006", "参数不能为空"),
    /** JSON 解析失败 */
    JSON_PARSE_ERROR("30007", "JSON解析失败，请检查请求体格式"),

    // ==================== 用户模块错误（40xxx）====================
    /** 用户名已存在 */
    USERNAME_EXISTS("40001", "用户名已存在"),
    /** 邮箱已存在 */
    EMAIL_EXISTS("40002", "邮箱已被注册"),
    /** 手机号已存在 */
    PHONE_EXISTS("40003", "手机号已被注册"),
    /** 用户不存在 */
    USER_NOT_EXIST("40004", "用户不存在"),
    /** 密码错误 */
    PASSWORD_ERROR("40005", "密码错误"),
    /** 两次密码不一致 */
    PASSWORD_CONFIRM_ERROR("40006", "两次输入的密码不一致"),
    /** 原密码错误 */
    OLD_PASSWORD_ERROR("40007", "原密码错误"),
    /** 不能删除自己 */
    CANNOT_DELETE_SELF("40008", "不能删除当前登录用户"),
    /** 不能修改管理员角色 */
    CANNOT_CHANGE_ADMIN_ROLE("40009", "不允许修改管理员角色"),
    /** 用户列表为空 */
    USER_LIST_EMPTY("40010", "用户列表为空"),

    // ==================== 区域模块错误（50xxx）====================
    /** 区域不存在 */
    REGION_NOT_EXIST("50001", "区域不存在"),
    /** 区域名称已存在 */
    REGION_NAME_EXISTS("50002", "区域名称已存在"),
    /** 区域编码已存在 */
    REGION_CODE_EXISTS("50003", "区域编码已存在"),
    /** 区域类型不合法 */
    REGION_TYPE_INVALID("50004", "区域类型不合法，必须为 administrative 或 monitor_point"),
    /** 土地类型不合法 */
    LAND_TYPE_INVALID("50005", "土地类型不合法"),
    /** 区域列表为空 */
    REGION_LIST_EMPTY("50006", "区域列表为空"),
    /** 区域未找到 */
    REGION_NOT_FOUND("50007", "未找到该区域信息，请检查名称或编码"),

    // ==================== 气象数据模块错误（60xxx）====================
    /** 气象数据不存在 */
    WEATHER_DATA_NOT_EXIST("60001", "未找到符合条件的气象数据"),
    /** 指定区域无气象数据 */
    WEATHER_REGION_EMPTY("60002", "该区域暂无气象数据"),
    /** 数据类型不合法 */
    DATA_TYPE_INVALID("60003", "数据类型不合法，支持: temperature, humidity, wind_speed, wind_direction, precipitation"),
    /** 时间范围不合法 */
    TIME_RANGE_INVALID("60004", "时间范围不合法，开始时间不能晚于结束时间"),
    /** 数据已存在 */
    WEATHER_DATA_DUPLICATE("60005", "该时间点的气象数据已存在，请勿重复添加"),
    /** 导出失败 */
    EXPORT_FAILED("60006", "数据导出失败"),
    /** 预警规则不存在 */
    ALERT_RULE_NOT_EXIST("60007", "预警规则不存在"),
    /** 无预警数据 */
    NO_ALERT_DATA("60008", "当前气象条件未触发任何预警"),
    /** 预警规则已存在 */
    ALERT_RULE_EXISTS("60009", "预警规则已存在，请勿重复添加"),

    // ==================== 文件模块错误（70xxx）====================
    /** 文件不存在 */
    FILE_NOT_FOUND("70001", "文件不存在"),
    /** 文件上传失败 */
    FILE_UPLOAD_FAILED("70002", "文件上传失败"),
    /** 文件删除失败 */
    FILE_DELETE_FAILED("70003", "文件删除失败"),
    /** 文件大小超过限制 */
    FILE_SIZE_EXCEEDED("70004", "文件大小超过限制（最大100MB）"),
    /** 文件类型不支持 */
    FILE_TYPE_NOT_SUPPORTED("70005", "不支持的文件类型，仅支持: .tif, .tiff, .nc, .grib"),
    /** 文件名不合法 */
    FILE_NAME_INVALID("70006", "文件名包含非法字符"),
    /** 文件内容不合法 */
    FILE_CONTENT_INVALID("70007", "文件内容格式不合法"),
    /** 文件保存失败 */
    FILE_SAVE_FAILED("70008", "文件保存到磁盘失败"),
    /** 文件已存在 */
    FILE_DUPLICATE("70009", "文件已存在，请勿重复上传"),
    /** 栅格数据不存在 */
    RASTER_NOT_FOUND("70010", "未找到指定类型的栅格数据"),
    /** 栅格文件损坏 */
    RASTER_CORRUPTED("70011", "栅格文件已损坏或无法读取"),
    /** 文件类型不合法 */
    INVALID_FILE_TYPE("70012", "文件类型不合法或者文件名为空"),
    /** 文件读取错误 */
    FILE_READ_ERROR("70013", "文件读取错误"),
    /** 行政边界不存在 */
    BOUNDARY_NOT_FOUND("70014", "行政边界不存在"),
    // ==================== 文件上传（80xxx）====================
    /** 文件类型不合法 */
    /** GeoJSON 文件类型不合法 */
    INVALID_GEOJSON("80001", "非法的 GeoJSON 文件"),
    /** 不支持的几何类型 */
    UNSUPPORTED_GEOMETRY_TYPE("80002", "不支持的几何类型"),
    /** 坐标超出 WGS84 范围 */
    INVALID_COORDINATE_RANGE("80003", "坐标超出 WGS84 范围");

    private final String code;
    private final String message;

    ResultCode(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
