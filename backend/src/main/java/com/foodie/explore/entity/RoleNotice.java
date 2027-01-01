package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色变更通知：管理员调整权限或创作者申请通过时写入，
 * 用户下次登录时弹窗告知，确认后标记已读。
 */
@Data
@TableName("role_notice")
public class RoleNotice {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** 1 升级 2 降级 */
    private Integer type;
    private String oldRole;
    private String newRole;
    private String reason;
    /** 0 未读 1 已读 */
    private Integer isRead;
    private LocalDateTime createTime;
}
