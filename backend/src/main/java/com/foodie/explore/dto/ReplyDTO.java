package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReplyDTO {

    @NotBlank(message = "请输入回复内容")
    @Size(max = 1000, message = "回复内容不能超过1000个字符")
    private String content;
}