package com.musfar.talep;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TalepApplication {

    public static void main(String[] args) {
        SpringApplication.run(TalepApplication.class, args);
    }
}
