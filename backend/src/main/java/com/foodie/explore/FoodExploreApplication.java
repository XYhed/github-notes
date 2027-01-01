package com.foodie.explore;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.foodie.explore.mapper")
public class FoodExploreApplication {

    public static void main(String[] args) {
        SpringApplication.run(FoodExploreApplication.class, args);
    }
}