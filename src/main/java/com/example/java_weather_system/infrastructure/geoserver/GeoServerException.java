package com.example.java_weather_system.infrastructure.geoserver;

/**
 * GeoServer 调用异常。
 *
 * <p>统一包装 RestClient 抛出的 Http 异常，让上层不感知 HTTP 细节。
 */
public class GeoServerException extends RuntimeException {

    public GeoServerException(String message, Throwable cause) {
        super(message, cause);
    }

    public GeoServerException(String message) {
        super(message);
    }
}
