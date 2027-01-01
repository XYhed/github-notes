package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.foodie.explore.common.BizException;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.dto.CommentDTO;
import com.foodie.explore.entity.Comment;
import com.foodie.explore.entity.Note;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.entity.User;
import com.foodie.explore.mapper.CommentMapper;
import com.foodie.explore.mapper.NoteMapper;
import com.foodie.explore.mapper.ShopMapper;
import com.foodie.explore.mapper.UserMapper;
import com.foodie.explore.security.LoginUser;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.util.AuditWordFilter;
import com.foodie.explore.vo.CommentVO;
import com.foodie.explore.vo.SimpleUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;
    private final NoteMapper noteMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;
    private final AuditWordFilter auditWordFilter;

    public PageResult<CommentVO> page(Integer targetType, Long targetId, int page, int size,
                                      String sort, Long viewerId) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getTargetType, targetType)
                .eq(Comment::getTargetId, targetId)
                .eq(Comment::getStatus, 1)
                .and(w -> w.isNull(Comment::getParentId).or().eq(Comment::getParentId, 0));
        if ("asc".equalsIgnoreCase(sort)) {
            wrapper.orderByAsc(Comment::getCreateTime).orderByAsc(Comment::getId);
        } else {
            wrapper.orderByDesc(Comment::getCreateTime).orderByDesc(Comment::getId);
        }
        Page<Comment> result = commentMapper.selectPage(new Page<>(page, size), wrapper);
        List<Comment> roots = result.getRecords();
        // 店铺评价与探店笔记都支持留言回复
        Map<Long, List<Comment>> replies = loadReplies(roots);
        List<CommentVO> records = assemble(roots, viewerId, replies, false);
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<CommentVO> pageMine(Long userId, int page, int size) {
        Page<Comment> result = commentMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getUserId, userId)
                        .orderByDesc(Comment::getCreateTime));
        return new PageResult<>(assemble(result.getRecords(), userId, Map.of(), true),
                result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<CommentVO> adminPage(int page, int size, Integer status, Integer targetType, String keyword, Long userId) {
        Page<Comment> result = commentMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Comment>()
                        .eq(status != null, Comment::getStatus, status)
                        .eq(targetType != null, Comment::getTargetType, targetType)
                        .eq(userId != null, Comment::getUserId, userId)
                        .like(keyword != null && !keyword.isBlank(), Comment::getContent, keyword)
                        .orderByDesc(Comment::getCreateTime));
        return new PageResult<>(assemble(result.getRecords(), null, Map.of(), true),
                result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    @Transactional
    public CommentVO add(CommentDTO dto, Long userId) {
        if (dto.getTargetType() == null || (dto.getTargetType() != 1 && dto.getTargetType() != 2)) {
            throw new BizException("评论目标类型不合法");
        }
        boolean isReply = dto.getParentId() != null && dto.getParentId() > 0;
        if (dto.getTargetType() == 1 && SecurityUtils.isAdmin() && !isReply) {
            throw new BizException("平台管理员不参与店铺评价");
        }
        if (dto.getTargetType() == 1) {
            Shop shop = shopMapper.selectById(dto.getTargetId());
            if (shop == null || shop.getStatus() == null || shop.getStatus() != 1) {
                throw new BizException(404, "店铺不存在或已下架");
            }
            if (dto.getRating() != null && !isReply) {
                // 打分评价：每位用户每天只能打一次分，留言不限次数
                Long ratedToday = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getUserId, userId)
                        .eq(Comment::getTargetType, 1)
                        .isNotNull(Comment::getRating)
                        .ge(Comment::getCreateTime, LocalDate.now().atStartOfDay()));
                if (ratedToday != null && ratedToday > 0) {
                    throw new BizException("每天只能发表一次打分评价，明天再来吧");
                }
            }
        } else {
            Note note = noteMapper.selectById(dto.getTargetId());
            if (note == null || note.getStatus() == null || note.getStatus() != 1) {
                throw new BizException(404, "探店内容不存在或未发布");
            }
        }

        Comment comment = new Comment();
        comment.setTargetType(dto.getTargetType());
        comment.setTargetId(dto.getTargetId());
        comment.setUserId(userId);
        comment.setContent(dto.getContent());
        comment.setLikeCount(0);
        comment.setStatus(auditWordFilter.contains(dto.getContent()) ? 0 : 1);
        comment.setRating(dto.getTargetType() == 1 && !isReply ? dto.getRating() : null);

        if (isReply) {
            Comment parent = commentMapper.selectById(dto.getParentId());
            if (parent == null || parent.getStatus() == null || parent.getStatus() != 1
                    || !parent.getTargetType().equals(dto.getTargetType())
                    || !parent.getTargetId().equals(dto.getTargetId())) {
                throw new BizException("回复的评论不存在");
            }
            comment.setParentId(parent.getParentId() == null || parent.getParentId() == 0
                    ? parent.getId() : parent.getParentId());
            comment.setReplyUserId(parent.getUserId());
            // 回复只是留言，不参与店铺打分
            comment.setRating(null);
        }

        commentMapper.insert(comment);

        if (comment.getStatus() == 1) {
            if (dto.getTargetType() == 2 && !isReply) {
                noteMapper.update(null, new UpdateWrapper<Note>().eq("id", dto.getTargetId())
                        .setSql("comment_count = comment_count + 1"));
            }
            if (comment.getRating() != null) {
                addShopScore(dto.getTargetId(), comment.getRating());
            }
        }
        return assemble(List.of(comment), userId, Map.of(), false).get(0);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BizException(404, "评论不存在");
        }
        if (!comment.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new BizException(403, "没有权限删除该评论");
        }
        if (comment.getStatus() != null && comment.getStatus() == 1) {
            comment.setStatus(0);
            commentMapper.updateById(comment);
            decreaseCounters(comment);
            if (comment.getParentId() == null || comment.getParentId() == 0) {
                commentMapper.update(null, new UpdateWrapper<Comment>()
                        .eq("parent_id", comment.getId())
                        .set("status", 0));
            }
        }
    }

    @Transactional
    public void changeStatus(Long id, Integer status, String remark) {
        if (status == null || (status != 0 && status != 1 && status != 2)) {
            throw new BizException("状态不合法");
        }
        if (status == 2 && (remark == null || remark.isBlank())) {
            throw new BizException("驳回时请填写审核意见");
        }
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BizException(404, "评论不存在");
        }
        int old = comment.getStatus() == null ? 1 : comment.getStatus();
        comment.setAuditRemark(status == 1 || remark == null || remark.isBlank() ? null : remark.trim());
        if (old == status) {
            commentMapper.updateById(comment);
            return;
        }
        comment.setStatus(status);
        commentMapper.updateById(comment);
        if (status == 1) {
            increaseCounters(comment);
        } else if (old == 1) {
            decreaseCounters(comment);
        }
        if (status != 1 && (comment.getParentId() == null || comment.getParentId() == 0)) {
            commentMapper.update(null, new UpdateWrapper<Comment>()
                    .eq("parent_id", comment.getId())
                    .set("status", 0));
        }
    }

    private void decreaseCounters(Comment comment) {
        boolean root = comment.getParentId() == null || comment.getParentId() == 0;
        if (comment.getTargetType() == 2 && root) {
            noteMapper.update(null, new UpdateWrapper<Note>().eq("id", comment.getTargetId())
                    .setSql("comment_count = GREATEST(comment_count - 1, 0)"));
        }
        if (comment.getRating() != null) {
            removeShopScore(comment.getTargetId(), comment.getRating());
        }
    }

    private void increaseCounters(Comment comment) {
        boolean root = comment.getParentId() == null || comment.getParentId() == 0;
        if (comment.getTargetType() == 2 && root) {
            noteMapper.update(null, new UpdateWrapper<Note>().eq("id", comment.getTargetId())
                    .setSql("comment_count = comment_count + 1"));
        }
        if (comment.getRating() != null) {
            addShopScore(comment.getTargetId(), comment.getRating());
        }
    }

    /**
     * 增量维护店铺综合评分，避免并发下的读改写覆盖。
     */
    private void addShopScore(Long shopId, int rating) {
        shopMapper.update(null, new UpdateWrapper<Shop>().eq("id", shopId)
                .setSql("score = ROUND((score * score_count + " + rating + ") / (score_count + 1), 2)")
                .setSql("score_count = score_count + 1"));
    }

    private void removeShopScore(Long shopId, int rating) {
        shopMapper.update(null, new UpdateWrapper<Shop>().eq("id", shopId)
                .setSql("score = CASE WHEN score_count <= 1 THEN 0 " +
                        "ELSE ROUND((score * score_count - " + rating + ") / (score_count - 1), 2) END")
                .setSql("score_count = CASE WHEN score_count <= 1 THEN 0 ELSE score_count - 1 END"));
    }

    private Map<Long, List<Comment>> loadReplies(List<Comment> roots) {
        if (roots.isEmpty()) {
            return Map.of();
        }
        List<Long> parentIds = roots.stream().map(Comment::getId).toList();
        List<Comment> children = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .in(Comment::getParentId, parentIds)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreateTime));
        return children.stream().collect(Collectors.groupingBy(Comment::getParentId));
    }

    private List<CommentVO> assemble(List<Comment> list, Long viewerId,
                                     Map<Long, List<Comment>> replies, boolean withTargetName) {
        if (list.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = list.stream().map(Comment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        list.stream().map(Comment::getReplyUserId).filter(Objects::nonNull).forEach(userIds::add);
        if (replies != null) {
            replies.values().forEach(children -> children.forEach(child -> {
                if (child.getUserId() != null) {
                    userIds.add(child.getUserId());
                }
                if (child.getReplyUserId() != null) {
                    userIds.add(child.getReplyUserId());
                }
            }));
        }
        Map<Long, User> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        Map<String, String> targetNames = withTargetName ? loadTargetNames(list) : Map.of();
        LoginUser viewer = SecurityUtils.current();
        boolean admin = viewer != null && "ADMIN".equals(viewer.getRole());

        List<CommentVO> result = new ArrayList<>();
        for (Comment comment : list) {
            CommentVO vo = toVO(comment, users, viewerId, admin, targetNames);
            if (replies != null && (comment.getParentId() == null || comment.getParentId() == 0)) {
                List<Comment> children = replies.getOrDefault(comment.getId(), List.of());
                vo.setReplies(children.stream()
                        .map(c -> toVO(c, users, viewerId, admin, targetNames))
                        .toList());
            }
            result.add(vo);
        }
        return result;
    }

    private CommentVO toVO(Comment comment, Map<Long, User> users, Long viewerId,
                           boolean admin, Map<String, String> targetNames) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setTargetType(comment.getTargetType());
        vo.setTargetId(comment.getTargetId());
        vo.setParentId(comment.getParentId());
        vo.setContent(comment.getContent());
        vo.setRating(comment.getRating());
        vo.setLikeCount(comment.getLikeCount());
        vo.setStatus(comment.getStatus());
        vo.setAuditRemark(comment.getAuditRemark());
        vo.setCreateTime(comment.getCreateTime());
        User user = users.get(comment.getUserId());
        vo.setUser(user == null ? null : SimpleUserVO.from(user));
        User replyUser = users.get(comment.getReplyUserId());
        vo.setReplyUser(replyUser == null ? null : SimpleUserVO.from(replyUser));
        boolean mine = viewerId != null && viewerId.equals(comment.getUserId());
        vo.setMine(mine);
        vo.setCanDelete(mine || admin);
        vo.setTargetName(targetNames.get(comment.getTargetType() + ":" + comment.getTargetId()));
        return vo;
    }

    private Map<String, String> loadTargetNames(List<Comment> list) {
        Set<Long> shopIds = list.stream().filter(c -> c.getTargetType() == 1)
                .map(Comment::getTargetId).collect(Collectors.toSet());
        Set<Long> noteIds = list.stream().filter(c -> c.getTargetType() == 2)
                .map(Comment::getTargetId).collect(Collectors.toSet());
        Map<String, String> names = new HashMap<>();
        if (!shopIds.isEmpty()) {
            shopMapper.selectBatchIds(shopIds).forEach(s -> names.put("1:" + s.getId(), s.getName()));
        }
        if (!noteIds.isEmpty()) {
            noteMapper.selectBatchIds(noteIds).forEach(n -> names.put("2:" + n.getId(), n.getTitle()));
        }
        return names;
    }
}
