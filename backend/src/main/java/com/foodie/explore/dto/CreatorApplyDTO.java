package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreatorApplyDTO {

    @NotBlank(message = "请输入真实姓名")
    @Size(max = 20, message = "姓名过长")
    private String realName;

    @NotBlank(message = "请输入联系电话")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 500, message = "创作经历不能超过500个字符")
    private String intro;

    @Size(max = 500, message = "作品链接过长")
    private String works;
}