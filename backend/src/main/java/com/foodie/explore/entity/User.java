package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    @JsonIgnore
    private String password;
    private String nickname;
    private String avatar;
    private String bio;
    /** 简介状态：1已发布 0待审核 2已驳回 */
    private Integer bioStatus;
    /** 待审核简介（含违规词时暂存，通过后替换 bio） */
    private String bioPending;
    /** 简介审核理由 */
    private String bioRemark;
    private String phone;
    private String email;
    /** USER / CREATOR / ADMIN */
    private String role;
    /** 1正常 0禁用 */
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
