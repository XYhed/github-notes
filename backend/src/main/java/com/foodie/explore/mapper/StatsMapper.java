package com.foodie.explore.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 后台统计查询。
 */
public interface StatsMapper {

    @Select("SELECT COUNT(*) FROM sys_user WHERE role <> 'ADMIN'")
    long countUsers();

    @Select("SELECT COUNT(*) FROM sys_user WHERE role = 'CREATOR'")
    long countCreators();

    @Select("SELECT COUNT(*) FROM shop WHERE status = 1")
    long countShops();

    @Select("SELECT COUNT(*) FROM note WHERE status = 1")
    long countNotes();

    @Select("SELECT COUNT(*) FROM comment WHERE status = 1")
    long countComments();

    @Select("SELECT COUNT(*) FROM sys_user WHERE DATE(create_time) = CURDATE()")
    long countTodayUsers();

    @Select("SELECT COUNT(*) FROM note WHERE DATE(create_time) = CURDATE()")
    long countTodayNotes();

    @Select("SELECT COUNT(*) FROM note WHERE status = 0")
    long countPendingNotes();

    @Select("SELECT COUNT(*) FROM creator_apply WHERE status = 0")
    long countPendingApplies();

    @Select("SELECT COUNT(*) FROM comment WHERE status = 0")
    long countPendingComments();

    @Select("SELECT IFNULL(SUM(view_count), 0) FROM shop")
    long sumShopViews();

    @Select("SELECT IFNULL(SUM(view_count), 0) FROM note")
    long sumNoteViews();

    @Select("SELECT (SELECT IFNULL(SUM(share_count), 0) FROM shop) + (SELECT IFNULL(SUM(share_count), 0) FROM note)")
    long sumShares();

    @Select("SELECT IFNULL(SUM(like_count), 0) FROM note")
    long sumNoteLikes();

    @Select("SELECT (SELECT IFNULL(SUM(favorite_count), 0) FROM note) + " +
            "(SELECT IFNULL(SUM(favorite_count), 0) FROM shop)")
    long sumFavorites();

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS total FROM sys_user " +
            "WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) GROUP BY day")
    List<Map<String, Object>> userTrend(@Param("days") int days);

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS total FROM note " +
            "WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) GROUP BY day")
    List<Map<String, Object>> noteTrend(@Param("days") int days);

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS total FROM comment " +
            "WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) GROUP BY day")
    List<Map<String, Object>> commentTrend(@Param("days") int days);

    @Select("SELECT c.name AS name, COUNT(s.id) AS total FROM category c " +
            "LEFT JOIN shop s ON s.category_id = c.id AND s.status = 1 GROUP BY c.id, c.name ORDER BY total DESC")
    List<Map<String, Object>> categoryStat();

    @Select("SELECT id, name, view_count AS viewCount, score, favorite_count AS favoriteCount " +
            "FROM shop WHERE status = 1 ORDER BY view_count DESC LIMIT #{limit}")
    List<Map<String, Object>> topShops(@Param("limit") int limit);

    @Select("SELECT id, title, view_count AS viewCount, like_count AS likeCount " +
            "FROM note WHERE status = 1 ORDER BY view_count DESC LIMIT #{limit}")
    List<Map<String, Object>> topNotes(@Param("limit") int limit);
}
