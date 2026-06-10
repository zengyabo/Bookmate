package com.bookmate.backend;

/**
 * BookmateApplication - 系统配置/组件类
 * Spring 配置、过滤器、WebSocket 处理器或应用入口
 */

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BookmateApplication {
    public static void main(String[] args) {
        SpringApplication.run(BookmateApplication.class, args);
    }
}
