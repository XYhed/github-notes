package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.foodie.explore.common.BizException;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.dto.AuditDTO;
import com.foodie.explore.dto.NoteDTO;
import com.foodie.explore.entity.Note;
import com.foodie.explore.entity.NoteFavorite;
import com.foodie.explore.entity.NoteLike;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.mapper.NoteFavoriteMapper;
import com.foodie.explore.mapper.NoteLikeMapper;
import com.foodie.explore.mapper.NoteMapper;
import com.foodie.explore.mapper.ShopMapper;
import com.foodie.explore.security.LoginUser;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.util.AuditWordFilter;
import com.foodie.explore.util.TextUtils;
import com.foodie.explore.vo.NoteVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoteService {

    private static final String DEFAULT_COVER = "/images/notes/default.jpg";

    private final NoteMapper noteMapper;
    private final NoteLikeMapper noteLikeMapper;
    private final NoteFavoriteMapper noteFavoriteMapper;
    private final ShopMapper shopMapper;
    private final NoteAssembler noteAssembler;
    private final AuditWordFilter auditWordFilter;

    public PageResult<NoteVO> page(int page, int size, Long shopId, Long userId, Integer type,
                                   String tag, String keyword, String sort, String authorRole, Long viewerId) {
        LambdaQueryWrapper<Note> wrapper = new LambdaQueryWrapper<Note>()
                .eq(Note::getStatus, 1)
                .eq(shopId != null, Note::getShopId, shopId)
                .eq(userId != null, Note::getUserId, userId)
                .eq(type != null, Note::getType, type)
                .like(tag != null && !tag.isBlank(), Note::getTags, tag);
        if ("CREATOR".equals(authorRole) || "USER".equals(authorRole)) {
            wrapper.apply("user_id IN (SELECT id FROM sys_user WHERE role = {0})", authorRole);
        }
        List<String> tokens = TextUtils.expandTokens(keyword);
        if (!tokens.isEmpty()) {
            // 笔记所属店铺名包含搜索词时，也把该店铺的笔记带出来
            LambdaQueryWrapper<Shop> shopWrapper = new LambdaQueryWrapper<Shop>().select(Shop::getId);
            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                if (i == 0) {
                    shopWrapper.like(Shop::getName, token);
                } else {
                    shopWrapper.or().like(Shop::getName, token);
                }
            }
            List<Long> shopIds = shopMapper.selectList(shopWrapper).stream()
                    .map(Shop::getId)
                    .toList();
            wrapper.and(w -> {
                for (int i = 0; i < tokens.size(); i++) {
                    String token = tokens.get(i);
                    if (i == 0) {
                        w.like(Note::getTitle, token)
                                .or().like(Note::getContent, token)
                                .or().like(Note::getTags, token);
                    } else {
                        w.or(x -> x.like(Note::getTitle, token)
                                .or().like(Note::getContent, token)
                                .or().like(Note::getTags, token));
                    }
                }
                if (!shopIds.isEmpty()) {
                    w.or().in(Note::getShopId, shopIds);
                }
            });
        }
        if (tokens.isEmpty()) {
            // 平台精选优先置顶，其余按所选排序
            wrapper.orderByDesc(Note::getFeatured);
            if ("hot".equals(sort)) {
                wrapper.orderByDesc(Note::getLikeCount)
                        .orderByDesc(Note::getFavoriteCount)
                        .orderByDesc(Note::getShareCount)
                        .orderByDesc(Note::getId);
            } else {
                wrapper.orderByDesc(Note::getCreateTime).orderByDesc(Note::getId);
            }
            return noteAssembler.toPage(noteMapper.selectPage(new Page<>(page, size), wrapper), viewerId);
        }
        // 关键词搜索：召回后按“标题 > 标签 > 正文 > 店铺名”的相关度排序
        List<Note> matched = noteMapper.selectList(wrapper);
        if (matched.isEmpty()) {
            return PageResult.empty(page, size);
        }
        List<Long> shopIds = matched.stream().map(Note::getShopId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> shopNames = shopIds.isEmpty() ? Map.of()
                : shopMapper.selectList(new LambdaQueryWrapper<Shop>().in(Shop::getId, shopIds))
                .stream().filter(s -> s.getId() != null && s.getName() != null)
                .collect(Collectors.toMap(Shop::getId, Shop::getName, (a, b) -> a));
        Map<Long, Integer> scores = new HashMap<>();
        for (Note note : matched) {
            scores.put(note.getId(), relevanceScore(note, tokens, shopNames, keyword));
        }
        Comparator<Note> relevance = Comparator
                .comparingInt((Note note) -> scores.getOrDefault(note.getId(), 0))
                .reversed();
        matched.sort(relevance.thenComparing(tieBreakComparator(sort)));
        int from = Math.max(0, (page - 1) * size);
        if (from >= matched.size()) {
            return PageResult.empty(page, size);
        }
        int to = Math.min(from + size, matched.size());
        List<NoteVO> records = noteAssembler.toVOList(matched.subList(from, to), viewerId);
        long pages = (matched.size() + size - 1) / size;
        return new PageResult<>(records, matched.size(), page, size, pages);
    }

    private int relevanceScore(Note note, List<String> tokens, Map<Long, String> shopNames, String keyword) {
        String title = note.getTitle() == null ? "" : note.getTitle();
        String content = note.getContent() == null ? "" : note.getContent();
        String tags = note.getTags() == null ? "" : note.getTags();
        String shopName = shopNames.getOrDefault(note.getShopId(), "");
        String phrase = keyword == null ? "" : keyword.trim();
        int score = 0;
        if (!phrase.isEmpty() && title.contains(phrase)) {
            score += 300;
        }
        for (String token : tokens) {
            if (title.contains(token)) {
                score += 60;
            }
            if (tags.contains(token)) {
                score += 25;
            }
            if (content.contains(token)) {
                score += 10;
            }
            if (!shopName.isEmpty() && shopName.contains(token)) {
                score += 18;
            }
        }
        return score;
    }

    private Comparator<Note> tieBreakComparator(String sort) {
        Comparator<Note> byHot = Comparator
                .comparingLong((Note note) -> note.getLikeCount() == null ? 0 : note.getLikeCount())
                .reversed()
                .thenComparing(Comparator.comparingLong((Note note) -> note.getFavoriteCount() == null ? 0 : note.getFavoriteCount()).reversed())
                .thenComparing(Comparator.comparingLong((Note note) -> note.getShareCount() == null ? 0 : note.getShareCount()).reversed());
        if ("hot".equals(sort)) {
            return byHot;
        }
        return Comparator.comparing((Note note) -> note.getCreateTime(),
                        Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()))
                .thenComparing(Comparator.comparingLong((Note note) -> note.getId() == null ? 0 : note.getId()).reversed());
    }

    public PageResult<NoteVO> adminPage(int page, int size, Integer status, Integer type,
                                        String keyword, Long userId, Long shopId) {
        LambdaQueryWrapper<Note> wrapper = new LambdaQueryWrapper<Note>()
                .eq(status != null, Note::getStatus, status)
                .eq(type != null, Note::getType, type)
                .eq(userId != null, Note::getUserId, userId)
                .eq(shopId != null, Note::getShopId, shopId)
                .like(keyword != null && !keyword.isBlank(), Note::getTitle, keyword)
                .orderByAsc(Note::getStatus)
                .orderByDesc(Note::getCreateTime);
        return noteAssembler.toPage(noteMapper.selectPage(new Page<>(page, size), wrapper), null);
    }

    /** 店铺维度笔记统计：每家店铺的笔记总数与已发布数 */
    public List<Map<String, Object>> shopNoteStats() {
        List<Map<String, Object>> rows = noteMapper.selectMaps(new QueryWrapper<Note>()
                .select("shop_id AS shopId", "COUNT(*) AS total", "SUM(status = 1) AS published")
                .groupBy("shop_id"));
        Map<Long, Map<String, Object>> byShop = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object id = row.get("shopId");
            if (id != null) {
                byShop.put(((Number) id).longValue(), row);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Shop shop : shopMapper.selectList(new LambdaQueryWrapper<Shop>().orderByAsc(Shop::getId))) {
            Map<String, Object> stat = byShop.get(shop.getId());
            Map<String, Object> item = new HashMap<>();
            item.put("shopId", shop.getId());
            item.put("shopName", shop.getName());
            item.put("total", stat == null ? 0L : ((Number) stat.get("total")).longValue());
            item.put("published", stat == null ? 0L : ((Number) stat.get("published")).longValue());
            result.add(item);
        }
        return result;
    }

    public NoteVO detail(Long id, Long viewerId) {
        Note note = noteMapper.selectById(id);
        if (note == null) {
            throw new BizException(404, "探店内容不存在");
        }
        boolean visible = note.getStatus() != null && note.getStatus() == 1;
        if (!visible) {
            LoginUser viewer = SecurityUtils.current();
            boolean owner = viewer != null && viewer.getId().equals(note.getUserId());
            if (!owner && !SecurityUtils.isAdmin()) {
                throw new BizException(404, "探店内容不存在或未发布");
            }
        } else {
            noteMapper.update(null, new UpdateWrapper<Note>()
                    .eq("id", id)
                    .setSql("view_count = view_count + 1"));
            note.setViewCount(note.getViewCount() == null ? 1 : note.getViewCount() + 1);
        }
        return noteAssembler.toVOList(List.of(note), viewerId).get(0);
    }

    @Transactional
    public NoteVO create(NoteDTO dto, Long userId) {
        if (!SecurityUtils.isAdmin() && !"CREATOR".equals(SecurityUtils.current().getRole())) {
            throw new BizException(403, "发布探店内容需先申请成为探店创作者");
        }
        checkMedia(dto);
        checkShop(dto.getShopId());
        Note note = new Note();
        fill(note, dto);
        note.setUserId(userId);
        note.setStatus(noteStatus(dto));
        note.setFeatured(0);
        note.setViewCount(0);
        note.setLikeCount(0);
        note.setFavoriteCount(0);
        note.setCommentCount(0);
        noteMapper.insert(note);
        return noteAssembler.toVOList(List.of(note), userId).get(0);
    }

    @Transactional
    public NoteVO update(Long id, NoteDTO dto, Long userId) {
        Note note = noteMapper.selectById(id);
        if (note == null) {
            throw new BizException(404, "探店内容不存在");
        }
        if (!note.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new BizException(403, "只能编辑自己发布的内容");
        }
        if (!SecurityUtils.isAdmin() && !"CREATOR".equals(SecurityUtils.current().getRole())) {
            throw new BizException(403, "重新申请成为探店创作者后才能编辑笔记");
        }
        checkMedia(dto);
        checkShop(dto.getShopId());
        fill(note, dto);
        note.setStatus(noteStatus(dto));
        note.setAuditRemark(null);
        if (SecurityUtils.isAdmin() && dto.getFeatured() != null) {
            note.setFeatured(dto.getFeatured() == 1 ? 1 : 0);
        }
        noteMapper.updateById(note);
        return noteAssembler.toVOList(List.of(note), userId).get(0);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Note note = noteMapper.selectById(id);
        if (note == null) {
            throw new BizException(404, "探店内容不存在");
        }
        if (!note.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new BizException(403, "没有权限删除该内容");
        }
        noteMapper.deleteById(id);
    }

    @Transactional
    public boolean like(Long id, Long userId, boolean like) {
        Note note = publishedNote(id);
        NoteLike existing = noteLikeMapper.selectOne(new LambdaQueryWrapper<NoteLike>()
                .eq(NoteLike::getNoteId, id).eq(NoteLike::getUserId, userId));
        if (like && existing == null) {
            NoteLike record = new NoteLike();
            record.setNoteId(id);
            record.setUserId(userId);
            noteLikeMapper.insert(record);
            noteMapper.update(null, new UpdateWrapper<Note>().eq("id", id)
                    .setSql("like_count = like_count + 1"));
        } else if (!like && existing != null) {
            noteLikeMapper.deleteById(existing.getId());
            noteMapper.update(null, new UpdateWrapper<Note>().eq("id", id)
                    .setSql("like_count = GREATEST(like_count - 1, 0)"));
        }
        return like;
    }

    @Transactional
    public boolean favorite(Long id, Long userId, boolean favorite) {
        publishedNote(id);
        NoteFavorite existing = noteFavoriteMapper.selectOne(new LambdaQueryWrapper<NoteFavorite>()
                .eq(NoteFavorite::getNoteId, id).eq(NoteFavorite::getUserId, userId));
        if (favorite && existing == null) {
            NoteFavorite record = new NoteFavorite();
            record.setNoteId(id);
            record.setUserId(userId);
            noteFavoriteMapper.insert(record);
            noteMapper.update(null, new UpdateWrapper<Note>().eq("id", id)
                    .setSql("favorite_count = favorite_count + 1"));
        } else if (!favorite && existing != null) {
            noteFavoriteMapper.deleteById(existing.getId());
            noteMapper.update(null, new UpdateWrapper<Note>().eq("id", id)
                    .setSql("favorite_count = GREATEST(favorite_count - 1, 0)"));
        }
        return favorite;
    }

    public List<NoteVO> recommend(int limit) {
        List<Note> notes = noteMapper.selectList(new LambdaQueryWrapper<Note>()
                .eq(Note::getStatus, 1)
                .orderByDesc(Note::getCreateTime)
                .orderByDesc(Note::getId)
                .last("LIMIT " + Math.min(Math.max(limit, 1), 20)));
        return noteAssembler.toVOList(notes, null);
    }

    @Transactional
    public void audit(Long id, AuditDTO dto) {
        Note note = noteMapper.selectById(id);
        if (note == null) {
            throw new BizException(404, "探店内容不存在");
        }
        if (dto.getStatus() < 1 || dto.getStatus() > 3) {
            throw new BizException("审核结果不合法");
        }
        if (dto.getStatus() == 2 && (dto.getAuditRemark() == null || dto.getAuditRemark().isBlank())) {
            throw new BizException("驳回时请填写审核意见");
        }
        note.setStatus(dto.getStatus());
        note.setAuditRemark(dto.getAuditRemark());
        noteMapper.updateById(note);
    }

    private Note publishedNote(Long id) {
        Note note = noteMapper.selectById(id);
        if (note == null || note.getStatus() == null || note.getStatus() != 1) {
            throw new BizException(404, "探店内容不存在或未发布");
        }
        return note;
    }

    /**
     * 发布即自动审核：标题、正文或标签命中违规词时转入待审核，否则直接发布。
     */
    private int noteStatus(NoteDTO dto) {
        String text = (dto.getTitle() == null ? "" : dto.getTitle())
                + " " + (dto.getContent() == null ? "" : dto.getContent())
                + " " + (dto.getTags() == null ? "" : String.join(" ", dto.getTags()));
        return auditWordFilter.contains(text) ? 0 : 1;
    }

    private void checkShop(Long shopId) {
        if (shopId == null) {
            return;
        }
        Shop shop = shopMapper.selectById(shopId);
        if (shop == null) {
            throw new BizException("关联店铺不存在");
        }
    }

    /**
     * 探店内容必须带媒体：图文至少一张图片，短视频必须上传视频。
     */
    private void checkMedia(NoteDTO dto) {
        int type = dto.getType() == null ? 1 : dto.getType();
        if (type == 2) {
            if (dto.getVideoUrl() == null || dto.getVideoUrl().isBlank()) {
                throw new BizException("请上传探店短视频");
            }
        } else if (dto.getImages() == null || dto.getImages().isEmpty()) {
            throw new BizException("请至少上传一张探店图片");
        }
    }

    private void fill(Note note, NoteDTO dto) {
        note.setTitle(dto.getTitle());
        note.setContent(dto.getContent());
        note.setShopId(dto.getShopId());
        note.setImages(TextUtils.join(dto.getImages()));
        note.setTags(TextUtils.join(dto.getTags()));
        note.setType(dto.getType() == null ? 1 : dto.getType());
        note.setVideoUrl(dto.getVideoUrl());
        String cover = dto.getCover();
        if (cover == null || cover.isBlank()) {
            cover = dto.getImages() == null || dto.getImages().isEmpty() ? null : dto.getImages().get(0);
        }
        note.setCover(cover);
    }
}
