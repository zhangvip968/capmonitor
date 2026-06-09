package com.nari.cap.test.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.test.context.TestConfiguration;

@TestConfiguration
@MapperScan("com.nari.cap.infrastructure.dao")
public class MybatisTestConfig {
}
