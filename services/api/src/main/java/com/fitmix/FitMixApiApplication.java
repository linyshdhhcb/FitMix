package com.fitmix;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.fitmix.**.persistence")
@SpringBootApplication
public class FitMixApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(FitMixApiApplication.class, args);
    }
}

