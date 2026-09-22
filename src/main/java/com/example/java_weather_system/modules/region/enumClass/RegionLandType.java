package com.example.java_weather_system.modules.region.enumClass;

import lombok.Getter;

@Getter
public enum RegionLandType {
    URBAN("urban", "城市"),
    RURAL("rural", "乡村"),
    FOREST("forest", "森林"),
    WATER("water", "水域"),
    DESERT("desert", "沙漠"),
    MOUNTAIN("mountain", "山地"),
    UNKNOWN("unknown", "未知");

    RegionLandType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
    private final String code;
    private final String desc;
    /**
     * 根据 code 获取枚举
     */
    public static RegionLandType fromCode(String code) {
        for (RegionLandType type : RegionLandType.values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 判断 code 是否有效
     */
    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
