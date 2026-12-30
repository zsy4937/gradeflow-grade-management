package com.zhiji.gradeflow;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
@MapperScan("com.zhiji.gradeflow.mapper")
public class GradeFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(GradeFlowApplication.class, args);
    }
}
