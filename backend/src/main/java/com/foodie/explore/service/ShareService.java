package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.foodie.explore.common.BizException;
import com.foodie.explore.dto.ShareDTO;
import com.foodie.explore.entity.Note;
import com.foodie.explore.entity.ShareRecord;
import com.foodie.explore.entity.Shop;
import com.foodie.explore.mapper.NoteMapper;
import com.foodie.explore.mapper.ShareRecordMapper;
import com.foodie.explore.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 分享记录：落库 + 目标分享量累计。
 */
@Service
@RequiredArgsConstructor
public class ShareService {

    private final ShareRecordMapper shareRecordMapper;
    private final ShopMapper shopMapper;
    private final NoteMapper noteMapper;

    @Transactional
    public Map<String, Object> share(ShareDTO dto, Long userId) {
        Integer type = dto == null ? null : dto.getTargetType();
        Long targetId = dto == null ? null : dto.getTargetId();
        if (type == null || (type != 1 && type != 2)) {
            throw new BizException("分享目标类型不合法");
        }
        if (targetId == null) {
            throw new BizException("分享目标不能为空");
        }

        ShareRecord record = new ShareRecord();
        record.setTargetType(type);
        record.setTargetId(targetId);
        record.setUserId(userId);
        record.setChannel(dto.getChannel() == null || dto.getChannel().isBlank() ? "link" : dto.getChannel());
        record.setCreateTime(LocalDateTime.now());

        long shareCount;
        if (type == 1) {
            Shop shop = shopMapper.selectById(targetId);
            if (shop == null || shop.getStatus() == null || shop.getStatus() != 1) {
                throw new BizException(404, "店铺不存在或已下架");
            }
            shopMapper.update(null, new UpdateWrapper<Shop>().eq("id", targetId)
                    .setSql("share_count = share_count + 1"));
            record.setNoteId(null);
            shareCount = shop.getShareCount() == null ? 1 : shop.getShareCount() + 1L;
        } else {
            Note note = noteMapper.selectById(targetId);
            if (note == null || note.getStatus() == null || note.getStatus() != 1) {
                throw new BizException(404, "探店内容不存在或未发布");
            }
            noteMapper.update(null, new UpdateWrapper<Note>().eq("id", targetId)
                    .setSql("share_count = share_count + 1"));
            record.setNoteId(targetId);
            shareCount = note.getShareCount() == null ? 1 : note.getShareCount() + 1L;
        }

        shareRecordMapper.insert(record);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("targetType", type);
        data.put("targetId", targetId);
        data.put("shareCount", shareCount);
        return data;
    }
}
