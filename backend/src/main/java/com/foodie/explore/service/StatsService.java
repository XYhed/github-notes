package com.foodie.explore.service;

import com.foodie.explore.mapper.StatsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final StatsMapper statsMapper;

    /**
     * 前台首页统计：平台规模、热门店铺与热门探店内容。
     */
    public Map<String, Object> home() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userCount", statsMapper.countUsers());
        data.put("creatorCount", statsMapper.countCreators());
        data.put("shopCount", statsMapper.countShops());
        data.put("noteCount", statsMapper.countNotes());
        data.put("commentCount", statsMapper.countComments());
        data.put("totalViews", statsMapper.sumShopViews() + statsMapper.sumNoteViews());
        data.put("shareCount", statsMapper.sumShares());
        data.put("likeCount", statsMapper.sumNoteLikes());
        data.put("favoriteCount", statsMapper.sumFavorites());
        data.put("hotShops", statsMapper.topShops(6));
        data.put("hotNotes", statsMapper.topNotes(6));
        data.put("categories", statsMapper.categoryStat());
        return data;
    }

    /**
     * 后台综合统计：待办数量与近 N 天用户 / 内容 / 评论趋势。
     */
    public Map<String, Object> admin(int days) {
        int span = Math.min(Math.max(days, 3), 30);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userCount", statsMapper.countUsers());
        data.put("creatorCount", statsMapper.countCreators());
        data.put("shopCount", statsMapper.countShops());
        data.put("noteCount", statsMapper.countNotes());
        data.put("commentCount", statsMapper.countComments());
        data.put("todayUsers", statsMapper.countTodayUsers());
        data.put("todayNotes", statsMapper.countTodayNotes());
        data.put("pendingNotes", statsMapper.countPendingNotes());
        data.put("pendingApplies", statsMapper.countPendingApplies());
        data.put("pendingComments", statsMapper.countPendingComments());
        data.put("totalViews", statsMapper.sumShopViews() + statsMapper.sumNoteViews());
        data.put("shareCount", statsMapper.sumShares());
        data.put("likeCount", statsMapper.sumNoteLikes());
        data.put("favoriteCount", statsMapper.sumFavorites());
        data.put("categories", statsMapper.categoryStat());
        data.put("topShops", statsMapper.topShops(8));
        data.put("topNotes", statsMapper.topNotes(8));
        data.put("trend", trend(span));
        return data;
    }

    private List<Map<String, Object>> trend(int days) {
        Map<String, Long> users = toDayMap(statsMapper.userTrend(days));
        Map<String, Long> notes = toDayMap(statsMapper.noteTrend(days));
        Map<String, Long> comments = toDayMap(statsMapper.commentTrend(days));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            String day = LocalDate.now().minusDays(i).toString();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", LocalDate.parse(day).format(formatter));
            item.put("users", users.getOrDefault(day, 0L));
            item.put("notes", notes.getOrDefault(day, 0L));
            item.put("comments", comments.getOrDefault(day, 0L));
            list.add(item);
        }
        return list;
    }

    private Map<String, Long> toDayMap(List<Map<String, Object>> rows) {
        return rows.stream().collect(Collectors.toMap(
                row -> String.valueOf(row.get("day")),
                row -> ((Number) row.get("total")).longValue(),
                Long::sum,
                LinkedHashMap::new));
    }
}
