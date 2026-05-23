package com.bookmate.backend;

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
