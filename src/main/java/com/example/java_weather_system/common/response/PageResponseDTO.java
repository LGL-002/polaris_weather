package com.example.java_weather_system.common.response;

import lombok.Data;

import java.util.List;

@Data
public class PageResponseDTO<T> {
    private List<T> list;
    private Long total;
    private Integer pageNum;
    private Integer pageSize;
    private Integer pages;

    public PageResponseDTO(List<T> list, Long total, Integer pageNum, Integer pageSize) {
        this.list = list;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.pages = (pageSize == null || pageSize == 0)
                ? 0
                : (int) Math.ceil((double) total / pageSize);
    }
}
