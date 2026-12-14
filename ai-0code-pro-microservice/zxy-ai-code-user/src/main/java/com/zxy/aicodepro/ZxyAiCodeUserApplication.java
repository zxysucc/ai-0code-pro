package com.zxy.aicodepro;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@EnableDubbo
@MapperScan("com.zxy.aicodepro.mapper")
@ComponentScan("com.zxy")
public class ZxyAiCodeUserApplication {
    public static void main(String[] args) {
        SpringApplication.run(ZxyAiCodeUserApplication.class, args);
    }
}