package com.foodie.explore.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.foodie.explore.entity.Note;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface NoteMapper extends BaseMapper<Note> {

    @Update("UPDATE note SET view_count = view_count + 1 WHERE id = #{id}")
    int increaseView(@Param("id") Long id);

    @Update("UPDATE note SET like_count = like_count + 1 WHERE id = #{id}")
    int increaseLike(@Param("id") Long id);

    @Update("UPDATE note SET like_count = GREATEST(like_count - 1, 0) WHERE id = #{id}")
    int decreaseLike(@Param("id") Long id);

    @Update("UPDATE note SET favorite_count = favorite_count + 1 WHERE id = #{id}")
    int increaseFavorite(@Param("id") Long id);

    @Update("UPDATE note SET favorite_count = GREATEST(favorite_count - 1, 0) WHERE id = #{id}")
    int decreaseFavorite(@Param("id") Long id);

    @Update("UPDATE note SET comment_count = comment_count + 1 WHERE id = #{id}")
    int increaseComment(@Param("id") Long id);

    @Update("UPDATE note SET comment_count = GREATEST(comment_count - 1, 0) WHERE id = #{id}")
    int decreaseComment(@Param("id") Long id);
}