package com.foodie.explore.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AuditDTO {

    /** 1通过 2驳回（内容：1发布 2驳回 3下架） */
    @NotNull(message = "请选择审核结果")
    private Integer status;

    @Size(max = 255, message = "审核意见过长")
    private String auditRemark;
}