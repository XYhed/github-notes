package com.foodie.explore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class NoteDTO {

    private Long id;

    @NotBlank(message = "请输入标题")
    @Size(max = 100, message = "标题不能超过100个字符")
    private String title;

    @NotBlank(message = "请输入探店内容")
    private String content;

    private Long shopId;
    private String cover;
    private List<String> images;
    private String videoUrl;
    /** 1图文 2短视频 */
    private Integer type;
    private List<String> tags;
    /** 仅管理员编辑后台笔记时生效：1 = 平台精选 */
    private Integer featured;
}
