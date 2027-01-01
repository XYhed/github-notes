package com.foodie.explore.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ShopDTO {

    private Long id;

    @NotBlank(message = "请输入店铺名称")
    @Size(max = 80, message = "店铺名称过长")
    private String name;

    @NotNull(message = "请选择菜系分类")
    private Long categoryId;

    @NotBlank(message = "请选择所在区域")
    private String region;

    @NotBlank(message = "请输入详细地址")
    private String address;

    @NotNull(message = "请输入人均消费")
    @DecimalMin(value = "0", message = "人均消费不能为负数")
    private BigDecimal avgPrice;

    private String businessHours;
    private String phone;
    private String cover;
    private List<String> images;
    private String description;
    private List<String> tags;
    private Integer status;

    @Valid
    private List<DishDTO> dishes;
}