package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DishDTO {

    private Long id;

    @NotBlank(message = "请输入菜品名称")
    private String name;

    @NotNull(message = "请输入菜品价格")
    private BigDecimal price;

    private String image;
    private String description;
    private Integer isRecommend;
    private Integer sort;
    private Integer status;
}
