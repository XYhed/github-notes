package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.foodie.explore.common.BizException;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.dto.DishDTO;
import com.foodie.explore.dto.ShopDTO;
import com.foodie.explore.entity.Category;
import com.foodie.explore.entity.Dish;
import com.foodie.explore.entity.Note;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.entity.ShopFavorite;
import com.foodie.explore.mapper.CategoryMapper;
import com.foodie.explore.mapper.DishMapper;
import com.foodie.explore.mapper.NoteMapper;
import com.foodie.explore.mapper.ShopFavoriteMapper;
import com.foodie.explore.mapper.ShopMapper;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.util.TextUtils;
import com.foodie.explore.vo.ShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShopService {

    private static final String DEFAULT_COVER = "/images/shops/default.jpg";

    private final ShopMapper shopMapper;
    private final CategoryMapper categoryMapper;
    private final DishMapper dishMapper;
    private final NoteMapper noteMapper;
    private final ShopFavoriteMapper shopFavoriteMapper;
    private final ShopAssembler shopAssembler;
    private final FilterOptionService filterOptionService;

    /**
     * 店铺列表：支持分类、区域、人均价格、关键词筛选与多种排序。
     */
    public PageResult<ShopVO> page(int page, int size, Long categoryId, String region,
                                   Integer minPrice, Integer maxPrice, String keyword,
                                   String sort, Long viewerId) {
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<Shop>()
                .eq(Shop::getStatus, 1)
                .eq(categoryId != null, Shop::getCategoryId, categoryId)
                .like(region != null && !region.isBlank(), Shop::getRegion, region)
                .ge(minPrice != null, Shop::getAvgPrice, minPrice)
                .le(maxPrice != null, Shop::getAvgPrice, maxPrice);
        List<String> tokens = TextUtils.expandTokens(keyword);
        if (!tokens.isEmpty()) {
            // 相关菜系：店铺所属菜系名里出现任意搜索词，例如搜“重庆火锅”能命中火锅类店铺
            List<Long> categoryIds = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                            .eq(Category::getStatus, 1)).stream()
                    .filter(c -> c.getName() != null
                            && tokens.stream().anyMatch(token -> c.getName().contains(token)))
                    .map(Category::getId)
                    .toList();
            // 相关菜品：菜品名里出现任意搜索词，例如搜“毛肚”能命中卖毛肚的店
            LambdaQueryWrapper<Dish> dishWrapper = new LambdaQueryWrapper<Dish>().select(Dish::getShopId);
            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                if (i == 0) {
                    dishWrapper.like(Dish::getName, token);
                } else {
                    dishWrapper.or().like(Dish::getName, token);
                }
            }
            List<Long> dishShopIds = dishMapper.selectList(dishWrapper).stream()
                    .map(Dish::getShopId)
                    .distinct()
                    .toList();
            wrapper.and(w -> {
                for (int i = 0; i < tokens.size(); i++) {
                    String token = tokens.get(i);
                    if (i == 0) {
                        w.like(Shop::getName, token)
                                .or().like(Shop::getAddress, token)
                                .or().like(Shop::getTags, token)
                                .or().like(Shop::getDescription, token);
                    } else {
                        w.or(x -> x.like(Shop::getName, token)
                                .or().like(Shop::getAddress, token)
                                .or().like(Shop::getTags, token)
                                .or().like(Shop::getDescription, token));
                    }
                }
                if (!categoryIds.isEmpty()) {
                    w.or().in(Shop::getCategoryId, categoryIds);
                }
                if (!dishShopIds.isEmpty()) {
                    w.or().in(Shop::getId, dishShopIds);
                }
            });
        }
        if (tokens.isEmpty()) {
            applySort(wrapper, sort);
            Page<Shop> result = shopMapper.selectPage(new Page<>(page, size), wrapper);
            return shopAssembler.toPage(result, viewerId, false);
        }
        // 关键词搜索：先召回全部命中，再按“相关度优先、热度/评分次级”排序后分页
        List<Shop> matched = shopMapper.selectList(wrapper);
        if (matched.isEmpty()) {
            return PageResult.empty(page, size);
        }
        Map<Long, String> categoryNames = categoryMapper.selectList(new LambdaQueryWrapper<Category>())
                .stream()
                .filter(c -> c.getId() != null && c.getName() != null)
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        List<Long> matchedIds = matched.stream().map(Shop::getId).filter(Objects::nonNull).toList();
        Map<Long, List<String>> dishNames = dishMapper.selectList(new LambdaQueryWrapper<Dish>()
                        .in(Dish::getShopId, matchedIds))
                .stream()
                .filter(d -> d.getShopId() != null && d.getName() != null)
                .collect(Collectors.groupingBy(Dish::getShopId,
                        Collectors.mapping(Dish::getName, Collectors.toList())));
        Map<Long, Integer> scores = new HashMap<>();
        for (Shop shop : matched) {
            scores.put(shop.getId(), relevanceScore(shop, tokens, categoryNames, dishNames, keyword));
        }
        Comparator<Shop> relevance = Comparator
                .comparingInt((Shop shop) -> scores.getOrDefault(shop.getId(), 0))
                .reversed();
        matched.sort("hot".equals(sort)
                ? relevance.thenComparing(tieBreakComparator("hot"))
                : tieBreakComparator(sort).thenComparing(relevance));
        int from = Math.max(0, (page - 1) * size);
        if (from >= matched.size()) {
            return PageResult.empty(page, size);
        }
        int to = Math.min(from + size, matched.size());
        List<ShopVO> records = shopAssembler.toVOList(matched.subList(from, to), viewerId, false);
        long pages = (matched.size() + size - 1) / size;
        return new PageResult<>(records, matched.size(), page, size, pages);
    }

    /**
     * 相关度打分：整词命中名称 > 名称命中分词 > 菜系 > 标签 > 菜品 > 地址 > 简介。
     */
    private int relevanceScore(Shop shop, List<String> tokens, Map<Long, String> categoryNames,
                               Map<Long, List<String>> dishNames, String keyword) {
        String name = safe(shop.getName());
        String tags = safe(shop.getTags());
        String address = safe(shop.getAddress());
        String description = safe(shop.getDescription());
        String category = safe(categoryNames.get(shop.getCategoryId()));
        String phrase = safe(keyword).trim();
        int score = 0;
        if (!phrase.isEmpty() && name.equalsIgnoreCase(phrase)) {
            score += 600;
        }
        if (!phrase.isEmpty() && name.contains(phrase)) {
            score += 250;
        }
        for (String token : tokens) {
            if (name.contains(token)) {
                score += 50;
            }
            if (category.contains(token)) {
                score += 25;
            }
            if (tags.contains(token)) {
                score += 18;
            }
            if (address.contains(token)) {
                score += 8;
            }
            if (description.contains(token)) {
                score += 4;
            }
        }
        List<String> dishes = dishNames.getOrDefault(shop.getId(), List.of());
        if (dishes.stream().anyMatch(dish -> tokens.stream().anyMatch(dish::contains))) {
            score += 20;
        }
        return score;
    }

    /**
     * 相关度相同时，沿用列表页原有的排序规则。
     */
    private Comparator<Shop> tieBreakComparator(String sort) {
        String key = sort == null ? "" : sort;
        switch (key) {
            case "hot":
                return Comparator.comparingLong((Shop shop) -> nvl(shop.getViewCount())).reversed()
                        .thenComparing(Comparator.comparingLong((Shop shop) -> nvl(shop.getFavoriteCount())).reversed());
            case "score":
                return Comparator.comparingDouble((Shop shop) -> shop.getScore() == null ? 0 : shop.getScore().doubleValue()).reversed()
                        .thenComparing(Comparator.comparingLong((Shop shop) -> nvl(shop.getScoreCount())).reversed());
            case "priceAsc":
                return Comparator.comparingDouble((Shop shop) -> shop.getAvgPrice() == null ? 0 : shop.getAvgPrice().doubleValue());
            case "priceDesc":
                return Comparator.comparingDouble((Shop shop) -> shop.getAvgPrice() == null ? 0 : shop.getAvgPrice().doubleValue()).reversed();
            default:
                return Comparator.comparing((Shop shop) -> shop.getCreateTime(),
                                Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()))
                        .thenComparing(Comparator.comparingLong((Shop shop) -> nvl(shop.getId())).reversed());
        }
    }

    private long nvl(Number value) {
        return value == null ? 0 : value.longValue();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public PageResult<ShopVO> adminPage(int page, int size, String keyword, Long categoryId, Integer status) {
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<Shop>()
                .eq(categoryId != null, Shop::getCategoryId, categoryId)
                .eq(status != null, Shop::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), Shop::getName, keyword)
                .orderByDesc(Shop::getCreateTime);
        return shopAssembler.toPage(shopMapper.selectPage(new Page<>(page, size), wrapper), null, false);
    }

    private void applySort(LambdaQueryWrapper<Shop> wrapper, String sort) {
        if ("hot".equals(sort)) {
            wrapper.orderByDesc(Shop::getViewCount).orderByDesc(Shop::getFavoriteCount);
        } else if ("score".equals(sort)) {
            wrapper.orderByDesc(Shop::getScore).orderByDesc(Shop::getScoreCount);
        } else if ("priceAsc".equals(sort)) {
            wrapper.orderByAsc(Shop::getAvgPrice);
        } else if ("priceDesc".equals(sort)) {
            wrapper.orderByDesc(Shop::getAvgPrice);
        } else {
            wrapper.orderByDesc(Shop::getCreateTime).orderByDesc(Shop::getId);
        }
    }

    public ShopVO detail(Long id, Long viewerId) {
        Shop shop = shopMapper.selectById(id);
        if (shop == null || (shop.getStatus() != null && shop.getStatus() == 0 && !SecurityUtils.isAdmin())) {
            throw new BizException(404, "店铺不存在或已下架");
        }
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, id)
                .setSql("view_count = view_count + 1"));
        shop.setViewCount(shop.getViewCount() == null ? 1 : shop.getViewCount() + 1);
        return shopAssembler.toVOList(List.of(shop), viewerId, true).get(0);
    }

    public List<ShopVO> hot(int limit) {
        int size = Math.min(Math.max(limit, 1), 20);
        List<Long> configured = filterOptionService.hotShopIds();
        if (!configured.isEmpty()) {
            List<Shop> configuredShops = shopMapper.selectBatchIds(configured).stream()
                    .filter(shop -> shop.getStatus() != null && shop.getStatus() == 1)
                    .sorted(java.util.Comparator.comparingInt(shop -> {
                        int index = configured.indexOf(shop.getId());
                        return index < 0 ? Integer.MAX_VALUE : index;
                    }))
                    .limit(size)
                    .toList();
            if (!configuredShops.isEmpty()) {
                return shopAssembler.toVOList(configuredShops, null, false);
            }
        }
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getStatus, 1)
                .orderByDesc(Shop::getViewCount)
                .orderByDesc(Shop::getScore)
                .last("LIMIT " + size));
        return shopAssembler.toVOList(shops, null, false);
    }

    public List<String> regions() {
        List<String> configured = filterOptionService.regionLabels();
        if (!configured.isEmpty()) {
            return configured;
        }
        QueryWrapper<Shop> wrapper = new QueryWrapper<Shop>()
                .select("DISTINCT region")
                .eq("status", 1)
                .isNotNull("region")
                .orderByAsc("region");
        return shopMapper.selectObjs(wrapper).stream()
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .toList();
    }

    @Transactional
    public ShopVO create(ShopDTO dto, Long adminId) {
        checkCategory(dto.getCategoryId());
        Shop shop = new Shop();
        fill(shop, dto);
        shop.setScore(java.math.BigDecimal.ZERO);
        shop.setScoreCount(0);
        shop.setViewCount(0);
        shop.setFavoriteCount(0);
        shop.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        shop.setCreateBy(adminId);
        shopMapper.insert(shop);
        syncDishes(shop.getId(), dto.getDishes());
        return shopAssembler.toVOList(List.of(shop), null, true).get(0);
    }

    @Transactional
    public ShopVO update(Long id, ShopDTO dto) {
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BizException(404, "店铺不存在");
        }
        checkCategory(dto.getCategoryId());
        fill(shop, dto);
        if (dto.getStatus() != null) {
            shop.setStatus(dto.getStatus());
        }
        shopMapper.updateById(shop);
        if (dto.getDishes() != null) {
            syncDishes(id, dto.getDishes());
        }
        return shopAssembler.toVOList(List.of(shop), null, true).get(0);
    }

    public void delete(Long id) {
        Long noteCount = noteMapper.selectCount(new LambdaQueryWrapper<Note>().eq(Note::getShopId, id));
        if (noteCount != null && noteCount > 0) {
            throw new BizException("该店铺下仍有探店内容，无法删除");
        }
        shopMapper.deleteById(id);
    }

    public void changeStatus(Long id, Integer status) {
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BizException(404, "店铺不存在");
        }
        shop.setStatus(status);
        shopMapper.updateById(shop);
    }

    /**
     * 收藏 / 取消收藏店铺。
     */
    @Transactional
    public boolean favorite(Long shopId, Long userId, boolean favorite) {
        Shop shop = shopMapper.selectById(shopId);
        if (shop == null) {
            throw new BizException(404, "店铺不存在");
        }
        ShopFavorite existing = shopFavoriteMapper.selectOne(new LambdaQueryWrapper<ShopFavorite>()
                .eq(ShopFavorite::getUserId, userId)
                .eq(ShopFavorite::getShopId, shopId));
        if (favorite && existing == null) {
            ShopFavorite record = new ShopFavorite();
            record.setUserId(userId);
            record.setShopId(shopId);
            shopFavoriteMapper.insert(record);
            shopMapper.update(null, new UpdateWrapper<Shop>()
                    .eq("id", shopId)
                    .setSql("favorite_count = favorite_count + 1"));
        } else if (!favorite && existing != null) {
            shopFavoriteMapper.deleteById(existing.getId());
            shopMapper.update(null, new UpdateWrapper<Shop>()
                    .eq("id", shopId)
                    .setSql("favorite_count = GREATEST(favorite_count - 1, 0)"));
        }
        return favorite;
    }

    public List<Dish> dishes(Long shopId) {
        return dishMapper.selectList(new LambdaQueryWrapper<Dish>()
                .eq(Dish::getShopId, shopId)
                .orderByDesc(Dish::getIsRecommend)
                .orderByAsc(Dish::getSort));
    }

    @Transactional
    public Dish saveDish(Long shopId, DishDTO dto) {
        if (shopMapper.selectById(shopId) == null) {
            throw new BizException(404, "店铺不存在");
        }
        Dish dish = new Dish();
        dish.setId(dto.getId());
        dish.setShopId(shopId);
        dish.setName(dto.getName());
        dish.setPrice(dto.getPrice());
        dish.setImage(dto.getImage());
        dish.setDescription(dto.getDescription());
        dish.setIsRecommend(dto.getIsRecommend() == null ? 0 : dto.getIsRecommend());
        dish.setSort(dto.getSort() == null ? 0 : dto.getSort());
        if (dto.getStatus() != null) {
            dish.setStatus(dto.getStatus());
        } else if (dto.getId() == null) {
            dish.setStatus(1);
        }
        if (dish.getId() == null) {
            dishMapper.insert(dish);
        } else {
            dishMapper.updateById(dish);
        }
        return dishMapper.selectById(dish.getId());
    }

    public void deleteDish(Long dishId) {
        dishMapper.deleteById(dishId);
    }

    @Transactional
    public void updateDishStatus(Long dishId, Integer status) {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw new BizException(404, "菜品不存在");
        }
        dish.setStatus(status == null || status == 0 ? 0 : 1);
        dishMapper.updateById(dish);
    }

    private void syncDishes(Long shopId, List<DishDTO> dishes) {
        if (dishes == null) {
            return;
        }
        dishMapper.delete(new LambdaQueryWrapper<Dish>().eq(Dish::getShopId, shopId));
        for (DishDTO dto : dishes) {
            Dish dish = new Dish();
            dish.setShopId(shopId);
            dish.setName(dto.getName());
            dish.setPrice(dto.getPrice());
            dish.setImage(dto.getImage());
            dish.setDescription(dto.getDescription());
            dish.setIsRecommend(dto.getIsRecommend() == null ? 0 : dto.getIsRecommend());
            dish.setSort(dto.getSort() == null ? 0 : dto.getSort());
            dishMapper.insert(dish);
        }
    }

    private void fill(Shop shop, ShopDTO dto) {
        shop.setName(dto.getName());
        shop.setCategoryId(dto.getCategoryId());
        shop.setRegion(dto.getRegion());
        shop.setAddress(dto.getAddress());
        shop.setAvgPrice(dto.getAvgPrice());
        shop.setBusinessHours(dto.getBusinessHours());
        shop.setPhone(dto.getPhone());
        shop.setImages(TextUtils.join(dto.getImages()));
        shop.setTags(TextUtils.join(dto.getTags()));
        shop.setDescription(dto.getDescription());
        String cover = dto.getCover();
        if (cover == null || cover.isBlank()) {
            cover = dto.getImages() == null || dto.getImages().isEmpty() ? null : dto.getImages().get(0);
        }
        shop.setCover(cover);
    }

    private void checkCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BizException("菜系分类不存在");
        }
    }
}
