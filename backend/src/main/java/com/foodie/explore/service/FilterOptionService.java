package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.foodie.explore.common.BizException;
import com.foodie.explore.dto.FilterOptionDTO;
import com.foodie.explore.entity.FilterOption;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.mapper.FilterOptionMapper;
import com.foodie.explore.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 区域、人均价格区间与热门推荐的管理与读取。
 */
@Service
@RequiredArgsConstructor
public class FilterOptionService {

    private static final Set<String> TYPES = Set.of("region", "price", "hot");

    private final FilterOptionMapper filterOptionMapper;
    private final ShopMapper shopMapper;

    public List<FilterOption> list(String type, boolean onlyEnabled) {
        LambdaQueryWrapper<FilterOption> wrapper = new LambdaQueryWrapper<FilterOption>()
                .eq(type != null && !type.isBlank(), FilterOption::getType, type)
                .eq(onlyEnabled, FilterOption::getStatus, 1)
                .orderByAsc(FilterOption::getSort)
                .orderByAsc(FilterOption::getId);
        List<FilterOption> options = filterOptionMapper.selectList(wrapper);
        if (!"hot".equals(type) || options.isEmpty()) {
            return options;
        }
        // 热门推荐默认按关联店铺的收藏量与点赞（评价）量排序，热度相同时再按手动排序值。
        List<Long> shopIds = options.stream().map(this::shopId).filter(java.util.Objects::nonNull).toList();
        if (shopIds.isEmpty()) {
            return options;
        }
        Map<Long, Shop> shops = shopMapper.selectBatchIds(shopIds).stream()
                .collect(Collectors.toMap(Shop::getId, Function.identity()));
        options.sort((a, b) -> {
            Shop sa = shops.get(shopId(a));
            Shop sb = shops.get(shopId(b));
            int ha = heat(sa);
            int hb = heat(sb);
            if (ha != hb) {
                return Integer.compare(hb, ha);
            }
            int va = sa == null || sa.getViewCount() == null ? 0 : sa.getViewCount();
            int vb = sb == null || sb.getViewCount() == null ? 0 : sb.getViewCount();
            if (va != vb) {
                return Integer.compare(vb, va);
            }
            return Integer.compare(a.getSort() == null ? 0 : a.getSort(), b.getSort() == null ? 0 : b.getSort());
        });
        return options;
    }

    private Long shopId(FilterOption option) {
        try {
            return Long.parseLong(option.getValue());
        } catch (RuntimeException e) {
            return null;
        }
    }

    private int heat(Shop shop) {
        if (shop == null) {
            return 0;
        }
        int favorite = shop.getFavoriteCount() == null ? 0 : shop.getFavoriteCount();
        int score = shop.getScoreCount() == null ? 0 : shop.getScoreCount();
        return favorite + score;
    }

    public List<String> regionLabels() {
        return list("region", true).stream().map(FilterOption::getLabel).toList();
    }

    public List<Long> hotShopIds() {
        return list("hot", true).stream()
                .map(option -> {
                    try {
                        return Long.parseLong(option.getValue());
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    @Transactional
    public FilterOption save(FilterOptionDTO dto) {
        if (!TYPES.contains(dto.getType())) {
            throw new BizException("筛选类型不合法");
        }
        if ("price".equals(dto.getType())) {
            validatePrice(dto.getValue());
        }
        if ("hot".equals(dto.getType())) {
            try {
                Long.parseLong(dto.getValue());
            } catch (NumberFormatException e) {
                throw new BizException("热门推荐需要关联店铺 id");
            }
        }
        FilterOption option = dto.getId() == null ? new FilterOption() : filterOptionMapper.selectById(dto.getId());
        if (option == null) {
            throw new BizException(404, "筛选项不存在");
        }
        option.setType(dto.getType());
        option.setLabel(dto.getLabel().trim());
        option.setValue(dto.getValue().trim());
        option.setSort(dto.getSort() == null ? 0 : dto.getSort());
        option.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        if (option.getId() == null) {
            filterOptionMapper.insert(option);
        } else {
            filterOptionMapper.updateById(option);
        }
        return option;
    }

    public void delete(Long id) {
        filterOptionMapper.deleteById(id);
    }

    private void validatePrice(String value) {
        String[] parts = value.split("-", -1);
        if (parts.length != 2) {
            throw new BizException("人均价格请使用“最低-最高”格式，如 30-60");
        }
        for (String part : parts) {
            if (!part.isBlank()) {
                try {
                    Integer.parseInt(part.trim());
                } catch (NumberFormatException e) {
                    throw new BizException("人均价格请使用“最低-最高”格式，如 30-60");
                }
            }
        }
    }
}
