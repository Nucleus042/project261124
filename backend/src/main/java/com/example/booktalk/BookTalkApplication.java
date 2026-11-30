package com.example.booktalk;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.booktalk.modules.**.mapper")
public class BookTalkApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookTalkApplication.class, args);
    }
}
