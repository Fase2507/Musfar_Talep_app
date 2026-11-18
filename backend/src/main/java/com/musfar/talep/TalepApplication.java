package com.musfar.talep;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableCaching
public class TalepApplication {

    public static void main(String[] args) {
        SpringApplication.run(TalepApplication.class, args);
    }
}
