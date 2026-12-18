package com.example.agri.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("prod")
@MapperScan("com.example.agri.mapper")
public class MybatisMapperConfig {
}
