package com.foodie.explore.vo;

import lombok.Data;

@Data
public class CreatorVO {

    private Long id;
    private String nickname;
    private String avatar;
    private String bio;
    private Long noteCount;
    private Long likeCount;
}
