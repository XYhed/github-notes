package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.foodie.explore.common.BizException;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.dto.AuditDTO;
import com.foodie.explore.dto.CreatorApplyDTO;
import com.foodie.explore.entity.CreatorApply;
import com.foodie.explore.entity.User;
import com.foodie.explore.mapper.CreatorApplyMapper;
import com.foodie.explore.mapper.UserMapper;
import com.foodie.explore.vo.CreatorApplyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CreatorService {

    private final CreatorApplyMapper creatorApplyMapper;
    private final UserMapper userMapper;
    private final RoleNoticeService roleNoticeService;

    @Transactional
    public CreatorApplyVO apply(Long userId, CreatorApplyDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if (!"USER".equals(user.getRole())) {
            throw new BizException("当前账号无需重复申请创作者资质");
        }
        Long pending = creatorApplyMapper.selectCount(new LambdaQueryWrapper<CreatorApply>()
                .eq(CreatorApply::getUserId, userId)
                .eq(CreatorApply::getStatus, 0));
        if (pending != null && pending > 0) {
            throw new BizException("已有待审核的申请，请耐心等待");
        }
        CreatorApply apply = new CreatorApply();
        apply.setUserId(userId);
        apply.setRealName(dto.getRealName());
        apply.setPhone(dto.getPhone());
        apply.setIntro(dto.getIntro());
        apply.setWorks(dto.getWorks());
        apply.setStatus(0);
        creatorApplyMapper.insert(apply);
        return toVO(creatorApplyMapper.selectById(apply.getId()), Map.of(userId, user));
    }

    public CreatorApplyVO latest(Long userId) {
        CreatorApply apply = creatorApplyMapper.selectOne(new LambdaQueryWrapper<CreatorApply>()
                .eq(CreatorApply::getUserId, userId)
                .orderByDesc(CreatorApply::getCreateTime)
                .last("LIMIT 1"));
        if (apply == null) {
            return null;
        }
        return toVO(apply, Map.of(userId, userMapper.selectById(userId)));
    }

    public PageResult<CreatorApplyVO> page(int page, int size, Integer status, String keyword) {
        LambdaQueryWrapper<CreatorApply> wrapper = new LambdaQueryWrapper<CreatorApply>()
                .eq(status != null, CreatorApply::getStatus, status)
                .orderByAsc(CreatorApply::getStatus)
                .orderByDesc(CreatorApply::getCreateTime);
        if (keyword != null && !keyword.isBlank()) {
            List<Long> userIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .like(User::getNickname, keyword).or().like(User::getUsername, keyword))
                    .stream().map(User::getId).toList();
            wrapper.and(w -> {
                w.like(CreatorApply::getRealName, keyword);
                if (!userIds.isEmpty()) {
                    w.or().in(CreatorApply::getUserId, userIds);
                }
            });
        }
        Page<CreatorApply> result = creatorApplyMapper.selectPage(new Page<>(page, size), wrapper);
        Set<Long> userIds = result.getRecords().stream().map(CreatorApply::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));
        List<CreatorApplyVO> records = result.getRecords().stream().map(a -> toVO(a, userMap)).toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    @Transactional
    public void audit(Long applyId, AuditDTO dto, Long adminId) {
        CreatorApply apply = creatorApplyMapper.selectById(applyId);
        if (apply == null) {
            throw new BizException(404, "申请记录不存在");
        }
        if (apply.getStatus() != 0) {
            throw new BizException("该申请已审核，请勿重复操作");
        }
        if (dto.getStatus() != 1 && dto.getStatus() != 2) {
            throw new BizException("审核结果不合法");
        }
        if (dto.getStatus() == 2 && (dto.getAuditRemark() == null || dto.getAuditRemark().isBlank())) {
            throw new BizException("驳回时请填写审核意见");
        }
        apply.setStatus(dto.getStatus());
        apply.setAuditRemark(dto.getAuditRemark());
        apply.setAuditorId(adminId);
        apply.setAuditTime(LocalDateTime.now());
        creatorApplyMapper.updateById(apply);

        if (dto.getStatus() == 1) {
            User user = userMapper.selectById(apply.getUserId());
            if (user != null) {
                String oldRole = user.getRole();
                user.setRole("CREATOR");
                userMapper.updateById(user);
                roleNoticeService.record(user.getId(), oldRole, "CREATOR", "创作者申请审核通过");
            }
        }
    }

    private CreatorApplyVO toVO(CreatorApply apply, Map<Long, User> userMap) {
        CreatorApplyVO vo = new CreatorApplyVO();
        vo.setId(apply.getId());
        vo.setUserId(apply.getUserId());
        vo.setRealName(apply.getRealName());
        vo.setPhone(apply.getPhone());
        vo.setIntro(apply.getIntro());
        vo.setWorks(apply.getWorks());
        vo.setStatus(apply.getStatus());
        vo.setAuditRemark(apply.getAuditRemark());
        vo.setAuditTime(apply.getAuditTime());
        vo.setCreateTime(apply.getCreateTime());
        User user = userMap.get(apply.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
        return vo;
    }
}
