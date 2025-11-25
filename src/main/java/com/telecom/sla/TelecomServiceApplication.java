package com.telecom.sla;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TelecomServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TelecomServiceApplication.class, args);
    }
}
