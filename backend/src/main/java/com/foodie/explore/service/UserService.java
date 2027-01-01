package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.foodie.explore.common.BizException;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.dto.PasswordDTO;
import com.foodie.explore.dto.ProfileDTO;
import com.foodie.explore.entity.Note;
import com.foodie.explore.entity.NoteFavorite;
import com.foodie.explore.entity.NoteLike;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.entity.ShopFavorite;
import com.foodie.explore.entity.User;
import com.foodie.explore.mapper.CommentMapper;
import com.foodie.explore.mapper.NoteFavoriteMapper;
import com.foodie.explore.mapper.NoteLikeMapper;
import com.foodie.explore.mapper.NoteMapper;
import com.foodie.explore.mapper.ShopFavoriteMapper;
import com.foodie.explore.mapper.ShopMapper;
import com.foodie.explore.mapper.UserMapper;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.vo.NoteVO;
import com.foodie.explore.vo.ShopVO;
import com.foodie.explore.vo.UserVO;
import com.foodie.explore.vo.CreatorVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final ShopMapper shopMapper;
    private final NoteMapper noteMapper;
    private final ShopFavoriteMapper shopFavoriteMapper;
    private final NoteFavoriteMapper noteFavoriteMapper;
    private final NoteLikeMapper noteLikeMapper;
    private final CommentMapper commentMapper;
    private final ShopAssembler shopAssembler;
    private final NoteAssembler noteAssembler;
    private final PasswordEncoder passwordEncoder;
    private final RoleNoticeService roleNoticeService;

    public UserVO profile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        UserVO vo = UserVO.from(user);
        vo.setNoteCount(noteMapper.selectCount(new LambdaQueryWrapper<Note>().eq(Note::getUserId, userId)));
        vo.setFavoriteShopCount(shopFavoriteMapper.selectCount(new LambdaQueryWrapper<ShopFavorite>()
                .eq(ShopFavorite::getUserId, userId)));
        vo.setFavoriteNoteCount(noteFavoriteMapper.selectCount(new LambdaQueryWrapper<NoteFavorite>()
                .eq(NoteFavorite::getUserId, userId)));
        vo.setCommentCount(commentMapper.selectCount(new LambdaQueryWrapper<com.foodie.explore.entity.Comment>()
                .eq(com.foodie.explore.entity.Comment::getUserId, userId)
                .eq(com.foodie.explore.entity.Comment::getStatus, 1)));
        return vo;
    }

    public UserVO updateProfile(Long userId, ProfileDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        String bio = dto.getBio() == null ? "" : dto.getBio().trim();
        if (bio.length() > 200) {
            throw new BizException("个人简介最多 200 字");
        }
        user.setNickname(dto.getNickname());
        user.setAvatar(dto.getAvatar());
        user.setBio(bio);
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        userMapper.updateById(user);
        return profile(userId);
    }

    public void changePassword(Long userId, PasswordDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
    }

    public PageResult<ShopVO> favoriteShops(Long userId, int page, int size) {
        Page<ShopFavorite> result = shopFavoriteMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<ShopFavorite>()
                        .eq(ShopFavorite::getUserId, userId)
                        .orderByDesc(ShopFavorite::getCreateTime));
        if (result.getRecords().isEmpty()) {
            return PageResult.empty(page, size);
        }
        List<Long> ids = result.getRecords().stream().map(ShopFavorite::getShopId).toList();
        Map<Long, Shop> shopMap = shopMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Shop::getId, Function.identity()));
        List<Shop> shops = new ArrayList<>();
        for (Long id : ids) {
            Shop shop = shopMap.get(id);
            if (shop != null) {
                shops.add(shop);
            }
        }
        List<ShopVO> records = shopAssembler.toVOList(shops, userId, false);
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<NoteVO> favoriteNotes(Long userId, int page, int size) {
        Page<NoteFavorite> result = noteFavoriteMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<NoteFavorite>()
                        .eq(NoteFavorite::getUserId, userId)
                        .orderByDesc(NoteFavorite::getCreateTime));
        if (result.getRecords().isEmpty()) {
            return PageResult.empty(page, size);
        }
        List<Long> ids = result.getRecords().stream().map(NoteFavorite::getNoteId).toList();
        Map<Long, Note> noteMap = noteMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Note::getId, Function.identity()));
        List<Note> notes = new ArrayList<>();
        for (Long id : ids) {
            Note note = noteMap.get(id);
            if (note != null) {
                notes.add(note);
            }
        }
        List<NoteVO> records = noteAssembler.toVOList(notes, userId);
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<NoteVO> likedNotes(Long userId, int page, int size) {
        Page<NoteLike> result = noteLikeMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<NoteLike>()
                        .eq(NoteLike::getUserId, userId)
                        .orderByDesc(NoteLike::getCreateTime));
        if (result.getRecords().isEmpty()) {
            return PageResult.empty(page, size);
        }
        List<Long> ids = result.getRecords().stream().map(NoteLike::getNoteId).toList();
        Map<Long, Note> noteMap = noteMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Note::getId, Function.identity()));
        List<Note> notes = new ArrayList<>();
        for (Long id : ids) {
            Note note = noteMap.get(id);
            if (note != null && note.getStatus() != null && note.getStatus() == 1) {
                notes.add(note);
            }
        }
        List<NoteVO> records = noteAssembler.toVOList(notes, userId);
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<NoteVO> myNotes(Long userId, Integer status, int page, int size) {
        Page<Note> result = noteMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Note>()
                        .eq(Note::getUserId, userId)
                        .eq(status != null, Note::getStatus, status)
                        .orderByDesc(Note::getCreateTime));
        return noteAssembler.toPage(result, userId);
    }

    public PageResult<UserVO> adminPage(int page, int size, String keyword, String role, Integer status) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(role != null && !role.isBlank(), User::getRole, role)
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getCreateTime);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getNickname, keyword)
                    .or().like(User::getPhone, keyword));
        }
        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        List<UserVO> records = result.getRecords().stream().map(user -> {
            UserVO vo = UserVO.from(user);
            vo.setNoteCount(noteMapper.selectCount(new LambdaQueryWrapper<Note>()
                    .eq(Note::getUserId, user.getId())));
            vo.setCommentCount(commentMapper.selectCount(new LambdaQueryWrapper<com.foodie.explore.entity.Comment>()
                    .eq(com.foodie.explore.entity.Comment::getUserId, user.getId())
                    .eq(com.foodie.explore.entity.Comment::getStatus, 1)));
            return vo;
        }).toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public void changeStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if ("ADMIN".equals(user.getRole())) {
            throw new BizException("不能禁用管理员账号");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public void resetPassword(Long id, String newPassword) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException("新密码不少于 6 位");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }

    /**
     * 修改用户角色（美食爱好者 / 探店创作者 / 平台管理员）。
     */
    public void changeRole(Long id, String role, String reason) {
        if (role == null || !List.of("USER", "CREATOR", "ADMIN").contains(role)) {
            throw new BizException("角色不合法");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        Long currentId = SecurityUtils.require().getId();
        if (currentId.equals(id) && !"ADMIN".equals(role)) {
            throw new BizException("不能修改自己的管理员权限");
        }
        if ("ADMIN".equals(user.getRole()) && !currentId.equals(id)) {
            throw new BizException("不能修改其他管理员账号");
        }
        String oldRole = user.getRole();
        if (role.equals(oldRole)) {
            return;
        }
        if ("USER".equals(role)) {
            if (reason == null || reason.isBlank()) {
                throw new BizException("降级为美食爱好者时请填写降级原因");
            }
            if (reason.trim().length() > 200) {
                throw new BizException("降级原因不能超过 200 字");
            }
            reason = reason.trim();
        } else {
            reason = null;
        }
        user.setRole(role);
        userMapper.updateById(user);
        roleNoticeService.record(id, oldRole, role, reason);
    }

    /**
     * 首页认证创作者板块：按笔记数 + 获赞数排序的创作者列表。
     */
    public List<CreatorVO> creators(int limit) {
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getRole, "CREATOR")
                .eq(User::getStatus, 1)
                .orderByDesc(User::getId));
        if (users.isEmpty()) {
            return List.of();
        }
        List<Long> ids = users.stream().map(User::getId).toList();
        List<Note> notes = noteMapper.selectList(new LambdaQueryWrapper<Note>()
                .in(Note::getUserId, ids)
                .eq(Note::getStatus, 1));
        Map<Long, List<Note>> grouped = notes.stream().collect(Collectors.groupingBy(Note::getUserId));
        List<CreatorVO> result = new ArrayList<>();
        for (User user : users) {
            List<Note> own = grouped.getOrDefault(user.getId(), List.of());
            CreatorVO vo = new CreatorVO();
            vo.setId(user.getId());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
            vo.setBio(user.getBio());
            vo.setNoteCount((long) own.size());
            vo.setLikeCount(own.stream().mapToLong(n -> n.getLikeCount() == null ? 0 : n.getLikeCount()).sum());
            result.add(vo);
        }
        result.sort((a, b) -> {
            int byNotes = Long.compare(b.getNoteCount(), a.getNoteCount());
            if (byNotes != 0) {
                return byNotes;
            }
            return Long.compare(b.getLikeCount(), a.getLikeCount());
        });
        return result.stream().limit(Math.max(1, Math.min(limit, 12))).toList();
    }
}
