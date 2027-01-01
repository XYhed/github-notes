package com.foodie.explore.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CommentVO {

    private Long id;
    private Integer targetType;
    private Long targetId;
    private Long parentId;
    private String content;
    private Integer rating;
    private Integer likeCount;
    private Integer status;
    private String auditRemark;
    private LocalDateTime createTime;

    private SimpleUserVO user;
    private SimpleUserVO replyUser;
    private List<CommentVO> replies;

    private Boolean mine;
    private Boolean canDelete;

    /** 管理端展示用：被评论对象名称 */
    private String targetName;
}
