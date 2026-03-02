package com.portfolio.jobs.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class JobApiServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(JobApiServiceApplication.class, args);
    }
}
