package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("note")
public class Note {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long shopId;
    private String title;
    private String content;
    private String cover;
    private String images;
    private String videoUrl;
    /** 1图文 2短视频 */
    private Integer type;
    private String tags;
    private Integer viewCount;
    private Integer likeCount;
    private Integer favoriteCount;
    private Integer commentCount;
    private Integer shareCount;
    /** 0待审核 1已发布 2已驳回 3已下架 */
    private Integer status;
    /** 1 = 平台精选 */
    private Integer featured;
    private String auditRemark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
