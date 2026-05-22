package com.lvyou.recommend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.lvyou.recommend.mapper")
public class LvyouRecommendApplication {

    public static void main(String[] args) {
        SpringApplication.run(LvyouRecommendApplication.class, args);
    }
}
