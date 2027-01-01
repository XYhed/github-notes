package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.entity.Category;
import com.foodie.explore.entity.Note;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.mapper.CategoryMapper;
import com.foodie.explore.mapper.NoteMapper;
import com.foodie.explore.mapper.ShopMapper;
import com.foodie.explore.util.TextUtils;
import com.foodie.explore.vo.NoteVO;
import com.foodie.explore.vo.ShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final ShopService shopService;
    private final NoteService noteService;
    private final ShopMapper shopMapper;
    private final NoteMapper noteMapper;
    private final CategoryMapper categoryMapper;

    /**
     * 综合搜索：返回店铺与探店内容两个分页结果。
     */
    public Map<String, Object> search(String keyword, int page, int size, String sort, Long viewerId) {
        Map<String, Object> data = new LinkedHashMap<>();
        if (keyword == null || keyword.isBlank()) {
            data.put("shops", PageResult.empty(page, size));
            data.put("notes", PageResult.empty(page, size));
            return data;
        }
        PageResult<ShopVO> shops = shopService.page(page, size, null, null, null, null, keyword,
                sort == null || sort.isBlank() ? "hot" : sort, viewerId);
        PageResult<NoteVO> notes = noteService.page(page, size, null, null, null, null, keyword, "hot", null, viewerId);
        data.put("shops", shops);
        data.put("notes", notes);
        return data;
    }

    /**
     * 热门搜索词：按店铺与探店内容标签出现频次统计。
     */
    public List<Map<String, Object>> hotKeywords(int limit) {
        int max = Math.min(Math.max(limit, 1), 20);
        Map<String, Integer> counter = new LinkedHashMap<>();
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getStatus, 1).isNotNull(Shop::getTags).last("LIMIT 200"));
        for (Shop shop : shops) {
            for (String tag : TextUtils.split(shop.getTags())) {
                counter.merge(tag, 1, Integer::sum);
            }
        }
        List<Note> notes = noteMapper.selectList(new LambdaQueryWrapper<Note>()
                .eq(Note::getStatus, 1).isNotNull(Note::getTags).last("LIMIT 200"));
        for (Note note : notes) {
            for (String tag : TextUtils.split(note.getTags())) {
                counter.merge(tag, 1, Integer::sum);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        counter.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(max)
                .forEach(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("keyword", entry.getKey());
                    item.put("count", entry.getValue());
                    result.add(item);
                });
        return result;
    }

    /**
     * 搜索联想：模仿购物网站的输入提示，返回店铺名、菜系、笔记标题与热门标签。
     */
    public List<Map<String, Object>> suggest(String keyword, int limit) {
        int max = Math.min(Math.max(limit, 1), 10);
        List<String> tokens = TextUtils.expandTokens(keyword);
        List<Map<String, Object>> result = new ArrayList<>();
        if (tokens.isEmpty()) {
            return result;
        }
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        List<Shop> shops = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getStatus, 1)
                .and(w -> {
                    for (int i = 0; i < tokens.size(); i++) {
                        String token = tokens.get(i);
                        if (i == 0) {
                            w.like(Shop::getName, token).or().like(Shop::getTags, token);
                        } else {
                            w.or().like(Shop::getName, token).or().like(Shop::getTags, token);
                        }
                    }
                })
                .orderByDesc(Shop::getViewCount)
                .last("LIMIT " + max));
        for (Shop shop : shops) {
            if (shop.getName() != null && seen.add(shop.getName())) {
                result.add(suggestItem("shop", shop.getName(), shop.getId()));
            }
        }
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1)
                .and(w -> {
                    for (int i = 0; i < tokens.size(); i++) {
                        if (i == 0) {
                            w.like(Category::getName, tokens.get(i));
                        } else {
                            w.or().like(Category::getName, tokens.get(i));
                        }
                    }
                }));
        for (Category category : categories) {
            if (result.size() < max && category.getName() != null && seen.add(category.getName())) {
                result.add(suggestItem("category", category.getName(), category.getId()));
            }
        }
        List<Note> notes = noteMapper.selectList(new LambdaQueryWrapper<Note>()
                .eq(Note::getStatus, 1)
                .and(w -> {
                    for (int i = 0; i < tokens.size(); i++) {
                        if (i == 0) {
                            w.like(Note::getTitle, tokens.get(i));
                        } else {
                            w.or().like(Note::getTitle, tokens.get(i));
                        }
                    }
                })
                .orderByDesc(Note::getViewCount)
                .last("LIMIT 3"));
        for (Note note : notes) {
            if (result.size() < max && note.getTitle() != null && seen.add(note.getTitle())) {
                result.add(suggestItem("note", note.getTitle(), note.getId()));
            }
        }
        for (Map<String, Object> hot : hotKeywords(50)) {
            if (result.size() >= max) {
                break;
            }
            String word = String.valueOf(hot.get("keyword"));
            if (tokens.stream().anyMatch(word::contains) && seen.add(word)) {
                result.add(suggestItem("tag", word, null));
            }
        }
        return result;
    }

    private Map<String, Object> suggestItem(String type, String text, Long id) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type);
        item.put("text", text);
        item.put("id", id);
        return item;
    }
}
