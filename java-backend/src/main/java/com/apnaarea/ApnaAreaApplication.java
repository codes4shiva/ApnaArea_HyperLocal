package com.apnaarea;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ApnaAreaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApnaAreaApplication.class, args);
    }

}
