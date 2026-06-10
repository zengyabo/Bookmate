package com.bookmate.backend.config;

/**
 * DatabaseInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class DatabaseInitializer {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    @Bean
    CommandLineRunner initTables(JdbcTemplate jdbc) {
        return args -> {
            try {
                jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS book_battles (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        book_a_id BIGINT NOT NULL,
                        book_b_id BIGINT NOT NULL,
                        votes_a INT NOT NULL DEFAULT 0,
                        votes_b INT NOT NULL DEFAULT 0,
                        start_time DATETIME NOT NULL,
                        end_time DATETIME NOT NULL,
                        active BIT NOT NULL DEFAULT 1,
                        title VARCHAR(512)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
                log.info("book_battles 表已就绪");

                jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS book_battle_votes (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        battle_id BIGINT NOT NULL,
                        user_id BIGINT NOT NULL,
                        side VARCHAR(1) NOT NULL,
                        voted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE KEY uk_battle_user (battle_id, user_id)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
                log.info("book_battle_votes 表已就绪");

                jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS messages (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        sender_id BIGINT NOT NULL,
                        receiver_id BIGINT NOT NULL,
                        content TEXT NOT NULL,
                        sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        is_read BIT NOT NULL DEFAULT 0,
                        INDEX idx_sender (sender_id),
                        INDEX idx_receiver (receiver_id),
                        INDEX idx_sender_receiver (sender_id, receiver_id)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
                log.info("messages 表已就绪");
            } catch (Exception e) {
                log.error("建表失败: {}", e.getMessage(), e);
            }
        };
    }
}
