package com.foodie.explore.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RoleNoticeVO {

    private Long id;
    /** 1 升级 2 降级 */
    private Integer type;
    private String oldRole;
    private String newRole;
    private String reason;
    private LocalDateTime createTime;
}
