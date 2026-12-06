package com.example.java_weather_system.modules.alert.enumClass;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 预警记录处理状态（四态状态机）。
 *
 * <p>设计目的：替换原 is_resolved 布尔值，让「人工处理」与「系统静默关闭」
 * 在数据上可区分、可审计，同时让超时未处理的僵尸预警有兜底出口。
 *
 * <p>状态流转：
 * <pre>
 *   PENDING
 *     ├─ 管理员人工处理 ──→ MANUAL_RESOLVED（记录处理人 + 备注）
 *     ├─ 实测值恢复安全侧 → AUTO_RESOLVED（系统静默，resolved_by 为空）
 *     └─ 超过配置时长未处理 → EXPIRED（系统静默兜底，resolved_by 为空）
 * </pre>
 *
 * <p>三个终态之间不允许互相转换；终态记录不可再次人工处理。
 */
@Getter
@RequiredArgsConstructor
public enum AlertStatus {

    /** 待处理：预警刚产生、等待管理员处置的唯一活跃状态 */
    PENDING("PENDING", "待处理"),

    /** 人工处理：管理员通过处理接口关闭，带处理人与备注 */
    MANUAL_RESOLVED("MANUAL_RESOLVED", "人工处理"),

    /** 恢复静默：整点清理任务发现最新实测值已回到阈值安全侧，自动关闭 */
    AUTO_RESOLVED("AUTO_RESOLVED", "恢复自动关闭"),

    /** 超时静默：超过 app.alert.expire-hours 仍未处理，兜底自动关闭 */
    EXPIRED("EXPIRED", "超时自动关闭");

    /** 入库字符串值，与 DB CHECK 约束 chk_alert_status 保持一致 */
    private final String code;

    /** 中文展示名，供前端/日志使用 */
    private final String label;

    /**
     * 判断状态字符串是否为合法的四态值。
     *
     * <p>用途：分页查询的 status 入参白名单校验，拒绝非法值进 SQL 条件。
     *
     * @param code 前端传入的状态字符串
     * @return true 合法；null 或不匹配返回 false
     */
    public static boolean isValidCode(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        for (AlertStatus status : values()) {
            if (status.code.equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 终态判断：非 PENDING 即已关闭。
     *
     * <p>ResponseDTO 的 isResolved 由本方法推导，保持对旧前端的布尔契约不变。
     *
     * @param status 状态字符串（实体里以 String 存储）
     * @return true 表示该预警已关闭（人工或系统）
     */
    public static boolean isResolved(String status) {
        return !PENDING.code.equals(status);
    }

    /**
     * 按入库 code 取中文展示名，供 ResponseDTO 直接下发前端。
     *
     * @param code 状态字符串
     * @return 中文标签；入参为空或非法时返回 null，由调用方决定兜底
     */
    public static String labelOf(String code) {
        if (code == null) {
            return null;
        }
        for (AlertStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return null;
    }
}
