package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 前台筛选选项：区域（region）、人均价格区间（price）、热门推荐店铺（hot）。
 */
@Data
@TableName("filter_option")
public class FilterOption {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** region / price / hot */
    private String type;
    private String label;
    /** region: 区域名；price: min-max；hot: 店铺 id */
    private String value;
    private Integer sort;
    private Integer status;
    private LocalDateTime createTime;
}
