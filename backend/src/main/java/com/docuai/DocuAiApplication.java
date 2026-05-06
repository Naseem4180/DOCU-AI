package com.docuai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableCaching
@EnableAsync
public class DocuAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(DocuAiApplication.class, args);
    }
}
