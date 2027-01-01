package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryDTO {

    private Long id;

    @NotBlank(message = "请输入分类名称")
    @Size(max = 30, message = "分类名称过长")
    private String name;

    private String icon;
    private Integer sort;
    private Integer status;
}