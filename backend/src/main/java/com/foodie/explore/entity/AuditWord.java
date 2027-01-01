package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论违规词：命中任意词的评论自动转入待审核，可在后台增删。
 */
@Data
@TableName("audit_word")
public class AuditWord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String word;
    /** 辱骂 / 色情 / 广告导流 / 违法 / 其他 */
    private String category;
    private LocalDateTime createTime;
}
