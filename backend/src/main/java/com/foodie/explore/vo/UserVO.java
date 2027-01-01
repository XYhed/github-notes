package com.foodie.explore.vo;

import com.foodie.explore.entity.User;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String bio;
    private Integer bioStatus;
    private String bioPending;
    private String bioRemark;
    private String phone;
    private String email;
    private String role;
    private Integer status;
    private LocalDateTime createTime;

    private long noteCount;
    private long favoriteShopCount;
    private long favoriteNoteCount;
    private long commentCount;

    public static UserVO from(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setBio(user.getBio());
        vo.setBioStatus(user.getBioStatus());
        vo.setBioPending(user.getBioPending());
        vo.setBioRemark(user.getBioRemark());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
