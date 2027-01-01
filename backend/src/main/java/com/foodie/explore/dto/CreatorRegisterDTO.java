package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 探店创作者注册：账号信息 + 创作者资质信息，注册后进入平台审核。
 */
@Data
public class CreatorRegisterDTO {

    @NotBlank(message = "请输入账号")
    @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "账号需为4-20位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 20, message = "密码长度需为6-20位")
    private String password;

    @NotBlank(message = "请输入昵称")
    @Size(max = 20, message = "昵称不能超过20个字符")
    private String nickname;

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
