package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** 1店铺 2探店内容 */
    private Integer targetType;
    private Long targetId;
    private Long parentId;
    private Long replyUserId;
    private String content;
    private Integer rating;
    private Integer likeCount;
    /** 1正常 0已隐藏 */
    private Integer status;
    private String auditRemark;
    private LocalDateTime createTime;
}
