package com.edu.course;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 在线课程学习平台 - 启动类
 *
 * @author Claude Code
 * @since 2026-07-10
 */
@SpringBootApplication
@MapperScan("com.edu.course.mapper")
public class CoursePlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoursePlatformApplication.class, args);
        System.out.println("""

                ====================================================
                  在线课程学习平台 - 启动成功
                  端口: http://localhost:8080
                  Swagger: http://localhost:8080/swagger-ui.html
                ====================================================
                """);
    }
}
