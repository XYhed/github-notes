package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class FilterOptionDTO {

    private Long id;
    @NotBlank(message = "请选择筛选类型")
    private String type;
    @NotBlank(message = "请填写选项名称")
    @Size(max = 50, message = "选项名称不能超过 50 字")
    private String label;
    @NotBlank(message = "请填写选项值")
    @Size(max = 100, message = "选项值不能超过 100 字")
    private String value;
    private Integer sort = 0;
    private Integer status = 1;
}
