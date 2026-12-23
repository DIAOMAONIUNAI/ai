package edu.courseai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import edu.courseai.config.DeepSeekProperties;

@SpringBootApplication
@MapperScan("edu.courseai.mapper")
@EnableConfigurationProperties(DeepSeekProperties.class)
public class CourseAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(CourseAiApplication.class, args);
    }
}
