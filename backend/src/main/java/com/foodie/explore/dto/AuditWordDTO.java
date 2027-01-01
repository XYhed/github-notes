package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AuditWordDTO {

    @NotBlank(message = "请输入违规词")
    @Size(max = 64, message = "违规词最多 64 个字符")
    private String word;

    @NotBlank(message = "请选择分类")
    private String category;
}
