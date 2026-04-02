package com.reg.service;

import org.springframework.boot.SpringApplication;

public class TestMokiMarketBackendApplication {

    public static void main(String[] args) {
        SpringApplication.from(RegServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
