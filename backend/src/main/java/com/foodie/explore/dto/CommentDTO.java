package com.foodie.explore.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CommentDTO {

    /** 1店铺 2探店内容 */
    @NotNull(message = "缺少评论目标")
    private Integer targetType;

    @NotNull(message = "缺少评论目标")
    private Long targetId;

    @NotBlank(message = "请输入评论内容")
    @Size(max = 1000, message = "评论内容不能超过1000个字符")
    private String content;

    @Min(value = 1, message = "评分需在1-5之间")
    @Max(value = 5, message = "评分需在1-5之间")
    private Integer rating;

    private Long parentId;
}