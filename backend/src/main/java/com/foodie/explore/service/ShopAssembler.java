package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.entity.Category;
import com.foodie.explore.entity.Dish;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.entity.ShopFavorite;
import com.foodie.explore.mapper.CategoryMapper;
import com.foodie.explore.mapper.DishMapper;
import com.foodie.explore.mapper.ShopFavoriteMapper;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.util.TextUtils;
import com.foodie.explore.util.BusinessHours;
import com.foodie.explore.vo.ShopVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 店铺视图组装：批量补全分类、收藏状态与菜品，避免 N+1 查询。
 */
@Component
@RequiredArgsConstructor
public class ShopAssembler {

    private final CategoryMapper categoryMapper;
    private final ShopFavoriteMapper shopFavoriteMapper;
    private final DishMapper dishMapper;

    public ShopVO toVO(Shop shop, Long viewerId) {
        return toVOList(List.of(shop), viewerId, false).get(0);
    }

    public List<ShopVO> toVOList(List<Shop> shops, Long viewerId, boolean withDishes) {
        if (shops == null || shops.isEmpty()) {
            return List.of();
        }
        Set<Long> shopIds = shops.stream().map(Shop::getId).collect(Collectors.toSet());
        Set<Long> categoryIds = shops.stream().map(Shop::getCategoryId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> categoryNames = categoryIds.isEmpty() ? Map.of()
                : categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        Set<Long> favoriteIds = Set.of();
        if (viewerId != null) {
            favoriteIds = shopFavoriteMapper.selectList(new LambdaQueryWrapper<ShopFavorite>()
                            .eq(ShopFavorite::getUserId, viewerId)
                            .in(ShopFavorite::getShopId, shopIds))
                    .stream().map(ShopFavorite::getShopId).collect(Collectors.toSet());
        }

        Map<Long, List<Dish>> dishMap = Map.of();
        if (withDishes) {
            dishMap = dishMapper.selectList(new LambdaQueryWrapper<Dish>()
                            .in(Dish::getShopId, shopIds)
                            .eq(!SecurityUtils.isAdmin(), Dish::getStatus, 1)
                            .orderByDesc(Dish::getIsRecommend)
                            .orderByAsc(Dish::getSort))
                    .stream().collect(Collectors.groupingBy(Dish::getShopId));
        }

        Set<Long> finalFavoriteIds = favoriteIds;
        Map<Long, List<Dish>> finalDishMap = dishMap;
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Shanghai"));
        return shops.stream().map(shop -> {
            ShopVO vo = new ShopVO();
            vo.setId(shop.getId());
            vo.setName(shop.getName());
            vo.setCategoryId(shop.getCategoryId());
            vo.setCategoryName(categoryNames.get(shop.getCategoryId()));
            vo.setRegion(shop.getRegion());
            vo.setAddress(shop.getAddress());
            vo.setAvgPrice(shop.getAvgPrice());
            vo.setBusinessHours(shop.getBusinessHours());
            vo.setOpenNow(BusinessHours.isOpen(shop.getBusinessHours(), now));
            vo.setPhone(shop.getPhone());
            vo.setCover(shop.getCover());
            vo.setImages(TextUtils.split(shop.getImages()));
            vo.setDescription(shop.getDescription());
            vo.setTags(TextUtils.split(shop.getTags()));
            vo.setScore(shop.getScore());
            vo.setScoreCount(shop.getScoreCount());
        vo.setViewCount(shop.getViewCount());
        vo.setFavoriteCount(shop.getFavoriteCount());
        vo.setShareCount(shop.getShareCount());
            vo.setStatus(shop.getStatus());
            vo.setCreateTime(shop.getCreateTime());
            vo.setFavorited(finalFavoriteIds.contains(shop.getId()));
            vo.setDishes(finalDishMap.getOrDefault(shop.getId(), List.of()));
            return vo;
        }).collect(Collectors.toList());
    }

    public PageResult<ShopVO> toPage(IPage<Shop> page, Long viewerId, boolean withDishes) {
        List<ShopVO> list = toVOList(page.getRecords(), viewerId, withDishes);
        return new PageResult<>(list, page.getTotal(), page.getCurrent(), page.getSize(), page.getPages());
    }
}
