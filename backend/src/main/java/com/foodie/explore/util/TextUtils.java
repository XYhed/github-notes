package com.foodie.explore.util;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 逗号分隔字符串与集合之间的转换工具。
 */
public final class TextUtils {

    private TextUtils() {
    }

    public static List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public static String join(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .reduce((a, b) -> a + "," + b)
                .orElse(null);
    }

    public static String firstImage(String cover, List<String> images) {
        if (cover != null && !cover.isBlank()) {
            return cover;
        }
        if (images != null && !images.isEmpty()) {
            return images.get(0);
        }
        return null;
    }

    /**
     * 搜索关键词拆词：整词 + 中文二元切分。
     * 例如“重庆火锅”会得到 [重庆火锅, 重庆, 庆火, 火锅]，
     * 这样店铺名里只要有“火锅”就能被搜到，不要求连续出现完整的四个字。
     */
    public static List<String> searchTokens(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        String[] parts = keyword.trim().toLowerCase().split("[\\s,，、;；:：/|+]+");
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            set.add(part);
            for (int i = 0; i + 2 <= part.length(); i++) {
                set.add(part.substring(i, i + 2));
            }
        }
        List<String> tokens = new ArrayList<>(set);
        // “重庆”几乎出现在所有店铺地址里，和其他词一起搜索时会放大结果；
        // 只搜“重庆”时保留，和别的词组合时去掉，让“火锅”这类关键词决定结果。
        if (tokens.size() > 1) {
            List<String> meaningful = tokens.stream()
                    .filter(t -> !"重庆".equals(t) && !"重庆市".equals(t))
                    .toList();
            if (!meaningful.isEmpty()) {
                tokens = new ArrayList<>(meaningful);
            }
        }
        return tokens.size() > 12 ? tokens.subList(0, 12) : tokens;
    }

    /**
     * 餐饮领域同义词/近义词扩展：模仿电商搜索的 query rewriting。
     * 例如“火锅”会补充“老火锅、牛油火锅、九宫格”，提升召回。
     */
    private static final Map<String, List<String>> SYNONYMS = Map.ofEntries(
            Map.entry("火锅", List.of("老火锅", "牛油火锅", "九宫格")),
            Map.entry("小面", List.of("重庆小面", "豌杂面", "杂酱面")),
            Map.entry("串串", List.of("串串香")),
            Map.entry("烧烤", List.of("烤串", "烤肉")),
            Map.entry("奶茶", List.of("茶饮", "果茶")),
            Map.entry("咖啡", List.of("coffee", "咖啡厅")),
            Map.entry("甜品", List.of("冰粉", "汤圆", "甜点")),
            Map.entry("江湖菜", List.of("川菜", "家常菜")),
            Map.entry("毛肚", List.of("千层肚")),
            Map.entry("抄手", List.of("馄饨", "云吞"))
    );

    public static List<String> expandTokens(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> expanded = new LinkedHashSet<>(tokens);
        for (String token : tokens) {
            for (String alias : SYNONYMS.getOrDefault(token, List.of())) {
                expanded.add(alias);
            }
        }
        List<String> result = new ArrayList<>(expanded);
        return result.size() > 20 ? result.subList(0, 20) : result;
    }

    /**
     * 场景/口味意图词：模仿外卖平台的搜索理解，把“夜宵”“解辣”“聚餐”等
     * 意图词映射到具体品类，避免这类词搜索不到任何结果。
     */
    private static final Map<String, List<String>> INTENTS = Map.ofEntries(
            Map.entry("夜宵", List.of("烧烤", "烤串", "夜市", "小面")),
            Map.entry("宵夜", List.of("烧烤", "烤串", "夜市", "小面")),
            Map.entry("解辣", List.of("冰粉", "甜品", "凉糕", "汤圆")),
            Map.entry("一人食", List.of("小面", "小吃", "快餐")),
            Map.entry("一个人", List.of("小面", "小吃", "快餐")),
            Map.entry("聚餐", List.of("火锅", "江湖菜", "包间")),
            Map.entry("聚会", List.of("火锅", "江湖菜", "包间")),
            Map.entry("请客", List.of("火锅", "江湖菜", "包间")),
            Map.entry("约会", List.of("咖啡", "甜品", "西餐")),
            Map.entry("早餐", List.of("小面", "包子", "豆浆")),
            Map.entry("清淡", List.of("清汤", "鸳鸯", "汤锅")),
            Map.entry("不辣", List.of("清汤", "鸳鸯")),
            Map.entry("性价比", List.of("小面", "小吃")),
            Map.entry("便宜", List.of("小面", "小吃"))
    );

    public static List<String> expandTokens(String keyword) {
        List<String> result = new ArrayList<>(expandTokens(searchTokens(keyword)));
        if (keyword != null) {
            for (Map.Entry<String, List<String>> entry : INTENTS.entrySet()) {
                if (keyword.contains(entry.getKey())) {
                    result.addAll(entry.getValue());
                }
            }
        }
        LinkedHashSet<String> distinct = new LinkedHashSet<>(result);
        List<String> merged = new ArrayList<>(distinct);
        return merged.size() > 20 ? merged.subList(0, 20) : merged;
    }
}
