package com.foodie.explore.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.foodie.explore.entity.Shop;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ShopMapper extends BaseMapper<Shop> {

    @Update("UPDATE shop SET view_count = view_count + 1 WHERE id = #{id}")
    int increaseView(@Param("id") Long id);

    @Update("UPDATE shop SET favorite_count = favorite_count + 1 WHERE id = #{id}")
    int increaseFavorite(@Param("id") Long id);

    @Update("UPDATE shop SET favorite_count = GREATEST(favorite_count - 1, 0) WHERE id = #{id}")
    int decreaseFavorite(@Param("id") Long id);

    /**
     * 增量维护评分：保留历史评分基数，避免演示数据被少量新评价拉偏。
     */
    @Update("UPDATE shop SET score = ROUND((score * score_count + #{rating}) / (score_count + 1), 2), " +
            "score_count = score_count + 1 WHERE id = #{id}")
    int addRating(@Param("id") Long id, @Param("rating") int rating);

    @Update("UPDATE shop SET score = CASE WHEN score_count <= 1 THEN 5.00 " +
            "ELSE ROUND((score * score_count - #{rating}) / (score_count - 1), 2) END, " +
            "score_count = GREATEST(score_count - 1, 0) WHERE id = #{id}")
    int removeRating(@Param("id") Long id, @Param("rating") int rating);
}