package com.foodie.explore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("shop")
public class Shop {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long categoryId;
    private String region;
    private String address;
    private BigDecimal avgPrice;
    private String businessHours;
    private String phone;
    private String cover;
    private String images;
    private String description;
    private String tags;
    private BigDecimal score;
    private Integer scoreCount;
    private Integer viewCount;
    private Integer favoriteCount;
    private Integer shareCount;
    /** 1营业中 0已下架 */
    private Integer status;
    private Long createBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
