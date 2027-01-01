package com.foodie.explore.vo;

import lombok.Data;

@Data
public class LoginVO {

    private String token;
    private UserVO user;
    /** 登录时若有未读的角色变更通知，带出用于弹窗告知 */
    private RoleNoticeVO roleNotice;

    public LoginVO(String token, UserVO user) {
        this.token = token;
        this.user = user;
    }
}
