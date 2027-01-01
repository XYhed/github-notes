package com.foodie.explore.vo;

import com.foodie.explore.entity.User;
import lombok.Data;

@Data
public class SimpleUserVO {

    private Long id;
    private String nickname;
    private String avatar;
    private String role;
    private String bio;

    public static SimpleUserVO from(User user) {
        SimpleUserVO vo = new SimpleUserVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setBio(user.getBio());
        return vo;
    }
}
