package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_record")
public class ShareRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 1 店铺 2 探店笔记 */
    private Integer targetType;
    private Long targetId;
    private Long noteId;
    private Long userId;
    private String channel;
    private LocalDateTime createTime;
}
