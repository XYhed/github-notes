package com.foodie.explore.dto;

import lombok.Data;

/**
 * 分享记录入参。
 */
@Data
public class ShareDTO {

    /** 1 店铺 2 探店笔记 */
    private Integer targetType;
    private Long targetId;
    /** 分享渠道：link / wechat / poster / copy */
    private String channel;
}
