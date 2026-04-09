package com.financeassistant;

import net.devh.boot.grpc.server.autoconfigure.GrpcServerSecurityAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = GrpcServerSecurityAutoConfiguration.class)
@EnableScheduling
public class FinanceAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinanceAssistantApplication.class, args);
    }
}
