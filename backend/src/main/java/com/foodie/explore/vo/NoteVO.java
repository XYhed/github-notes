package com.foodie.explore.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class NoteVO {

    private Long id;
    private String title;
    private String content;
    private String cover;
    private List<String> images;
    private String videoUrl;
    private Integer type;
    private List<String> tags;
    private Integer viewCount;
    private Integer likeCount;
    private Integer favoriteCount;
    private Integer commentCount;
    private Integer shareCount;
    private Integer status;
    private Integer featured;
    private String auditRemark;
    private LocalDateTime createTime;

    private SimpleUserVO author;
    private Long shopId;
    private String shopName;
    private String shopRegion;

    private Boolean liked;
    private Boolean favorited;
    private Boolean mine;
}
