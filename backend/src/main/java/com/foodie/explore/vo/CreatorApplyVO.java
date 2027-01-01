package com.foodie.explore.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreatorApplyVO {

    private Long id;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private String realName;
    private String phone;
    private String intro;
    private String works;
    private Integer status;
    private String auditRemark;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
}