package com.financeassistant.bankimport;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BankImportApplication {
    public static void main(String[] args) {
        SpringApplication.run(BankImportApplication.class, args);
    }
}
