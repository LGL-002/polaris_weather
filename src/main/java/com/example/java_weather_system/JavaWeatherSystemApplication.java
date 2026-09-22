package com.example.java_weather_system;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.example.java_weather_system.**.mapper")
@EnableScheduling   // 启用定时任务
public class JavaWeatherSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(JavaWeatherSystemApplication.class, args);
    }

}
