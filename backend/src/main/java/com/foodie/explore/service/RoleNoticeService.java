package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.foodie.explore.entity.RoleNotice;
import com.foodie.explore.mapper.RoleNoticeMapper;
import com.foodie.explore.vo.RoleNoticeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 角色变更通知：升级/降级都写一条记录，用户登录时读取未读记录弹窗告知。
 */
@Service
@RequiredArgsConstructor
public class RoleNoticeService {

    private static final Map<String, Integer> RANK = Map.of("USER", 1, "CREATOR", 2, "ADMIN", 3);

    private final RoleNoticeMapper roleNoticeMapper;

    /**
     * 记录一次角色变更。reason 在降级时必填（由调用方校验），升级可为空。
     */
    @Transactional
    public void record(Long userId, String oldRole, String newRole, String reason) {
        if (userId == null || newRole == null || newRole.equals(oldRole)) {
            return;
        }
        int oldRank = RANK.getOrDefault(oldRole, 1);
        int newRank = RANK.getOrDefault(newRole, 1);
        if (oldRank == newRank) {
            return;
        }
        RoleNotice notice = new RoleNotice();
        notice.setUserId(userId);
        notice.setOldRole(oldRole);
        notice.setNewRole(newRole);
        notice.setType(newRank < oldRank ? 2 : 1);
        notice.setReason(reason);
        notice.setIsRead(0);
        notice.setCreateTime(LocalDateTime.now());
        roleNoticeMapper.insert(notice);
    }

    /** 最近一条未读通知（登录弹窗用）。 */
    public RoleNoticeVO latestUnread(Long userId) {
        RoleNotice notice = roleNoticeMapper.selectOne(new LambdaQueryWrapper<RoleNotice>()
                .eq(RoleNotice::getUserId, userId)
                .eq(RoleNotice::getIsRead, 0)
                .orderByDesc(RoleNotice::getId)
                .last("LIMIT 1"));
        return notice == null ? null : toVO(notice);
    }

    /** 最近一条降级通知（创作者申请页展示降级原因）。 */
    public RoleNoticeVO latestDemote(Long userId) {
        RoleNotice notice = roleNoticeMapper.selectOne(new LambdaQueryWrapper<RoleNotice>()
                .eq(RoleNotice::getUserId, userId)
                .eq(RoleNotice::getType, 2)
                .orderByDesc(RoleNotice::getId)
                .last("LIMIT 1"));
        return notice == null ? null : toVO(notice);
    }

    /** 用户点击“我已知晓”后，把该用户所有未读通知标记为已读。 */
    @Transactional
    public void markRead(Long userId) {
        roleNoticeMapper.update(null, new LambdaUpdateWrapper<RoleNotice>()
                .eq(RoleNotice::getUserId, userId)
                .eq(RoleNotice::getIsRead, 0)
                .set(RoleNotice::getIsRead, 1));
    }

    private RoleNoticeVO toVO(RoleNotice notice) {
        RoleNoticeVO vo = new RoleNoticeVO();
        vo.setId(notice.getId());
        vo.setType(notice.getType());
        vo.setOldRole(notice.getOldRole());
        vo.setNewRole(notice.getNewRole());
        vo.setReason(notice.getReason());
        vo.setCreateTime(notice.getCreateTime());
        return vo;
    }
}
