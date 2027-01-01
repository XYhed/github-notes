package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.entity.Note;
import com.foodie.explore.entity.NoteFavorite;
import com.foodie.explore.entity.NoteLike;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.entity.User;
import com.foodie.explore.mapper.NoteFavoriteMapper;
import com.foodie.explore.mapper.NoteLikeMapper;
import com.foodie.explore.mapper.ShopMapper;
import com.foodie.explore.mapper.UserMapper;
import com.foodie.explore.util.TextUtils;
import com.foodie.explore.vo.NoteVO;
import com.foodie.explore.vo.SimpleUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 探店内容视图组装：批量补全作者、关联店铺与当前用户的点赞 / 收藏状态。
 */
@Component
@RequiredArgsConstructor
public class NoteAssembler {

    private final UserMapper userMapper;
    private final ShopMapper shopMapper;
    private final NoteLikeMapper noteLikeMapper;
    private final NoteFavoriteMapper noteFavoriteMapper;

    public NoteVO toVO(Note note, Long viewerId) {
        return toVOList(List.of(note), viewerId).get(0);
    }

    public List<NoteVO> toVOList(List<Note> notes, Long viewerId) {
        if (notes == null || notes.isEmpty()) {
            return List.of();
        }
        Set<Long> noteIds = notes.stream().map(Note::getId).collect(Collectors.toSet());
        Set<Long> userIds = notes.stream().map(Note::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> shopIds = notes.stream().map(Note::getShopId)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, User> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, Shop> shops = shopIds.isEmpty() ? Map.of()
                : shopMapper.selectBatchIds(shopIds).stream()
                .collect(Collectors.toMap(Shop::getId, s -> s));

        Set<Long> likedIds = Set.of();
        Set<Long> favoriteIds = Set.of();
        if (viewerId != null) {
            likedIds = noteLikeMapper.selectList(new LambdaQueryWrapper<NoteLike>()
                            .eq(NoteLike::getUserId, viewerId).in(NoteLike::getNoteId, noteIds))
                    .stream().map(NoteLike::getNoteId).collect(Collectors.toSet());
            favoriteIds = noteFavoriteMapper.selectList(new LambdaQueryWrapper<NoteFavorite>()
                            .eq(NoteFavorite::getUserId, viewerId).in(NoteFavorite::getNoteId, noteIds))
                    .stream().map(NoteFavorite::getNoteId).collect(Collectors.toSet());
        }

        Set<Long> finalLiked = likedIds;
        Set<Long> finalFavorite = favoriteIds;
        Long finalViewer = viewerId;
        return notes.stream().map(note -> {
            NoteVO vo = new NoteVO();
            vo.setId(note.getId());
            vo.setTitle(note.getTitle());
            vo.setContent(note.getContent());
            vo.setCover(note.getCover());
            vo.setImages(TextUtils.split(note.getImages()));
            vo.setVideoUrl(note.getVideoUrl());
            vo.setType(note.getType());
            vo.setTags(TextUtils.split(note.getTags()));
            vo.setViewCount(note.getViewCount());
            vo.setLikeCount(note.getLikeCount());
            vo.setFavoriteCount(note.getFavoriteCount());
            vo.setCommentCount(note.getCommentCount());
        vo.setShareCount(note.getShareCount() == null ? 0 : note.getShareCount());
        vo.setStatus(note.getStatus());
        vo.setFeatured(note.getFeatured() == null ? 0 : note.getFeatured());
        vo.setAuditRemark(note.getAuditRemark());
            vo.setCreateTime(note.getCreateTime());
            User author = users.get(note.getUserId());
            vo.setAuthor(author == null ? null : SimpleUserVO.from(author));
            vo.setShopId(note.getShopId());
            Shop shop = note.getShopId() == null ? null : shops.get(note.getShopId());
            vo.setShopName(shop == null ? null : shop.getName());
            vo.setShopRegion(shop == null ? null : shop.getRegion());
            vo.setLiked(finalLiked.contains(note.getId()));
            vo.setFavorited(finalFavorite.contains(note.getId()));
            vo.setMine(finalViewer != null && finalViewer.equals(note.getUserId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public PageResult<NoteVO> toPage(IPage<Note> page, Long viewerId) {
        List<NoteVO> list = toVOList(page.getRecords(), viewerId);
        return new PageResult<>(list, page.getTotal(), page.getCurrent(), page.getSize(), page.getPages());
    }
}
