package com.foodie.explore.vo;

import com.foodie.explore.entity.Dish;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ShopVO {

    private Long id;
    private String name;
    private Long categoryId;
    private String categoryName;
    private String region;
    private String address;
    private BigDecimal avgPrice;
    private String businessHours;
    /** 按营业时间实时计算：true 营业中 / false 已打烊 / null 无法判断 */
    private Boolean openNow;
    private String phone;
    private String cover;
    private List<String> images;
    private String description;
    private List<String> tags;
    private BigDecimal score;
    private Integer scoreCount;
    private Integer viewCount;
    private Integer favoriteCount;
    private Integer shareCount;
    private Integer status;
    private LocalDateTime createTime;
    private Boolean favorited;
    private List<Dish> dishes;
}
