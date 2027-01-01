package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.foodie.explore.common.BizException;
import com.foodie.explore.common.PageResult;
import com.foodie.explore.dto.AuditWordDTO;
import com.foodie.explore.entity.AuditWord;
import com.foodie.explore.mapper.AuditWordMapper;
import com.foodie.explore.util.AuditWordFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditWordService {

    private static final List<String> CATEGORIES = List.of("辱骂", "色情", "广告导流", "违法", "其他");

    private final AuditWordMapper auditWordMapper;
    private final AuditWordFilter auditWordFilter;

    public List<String> categories() {
        return CATEGORIES;
    }

    public PageResult<AuditWord> page(String keyword, String category, int page, int size) {
        Page<AuditWord> result = auditWordMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<AuditWord>()
                        .like(keyword != null && !keyword.isBlank(), AuditWord::getWord, keyword == null ? null : keyword.trim())
                        .eq(category != null && !category.isBlank(), AuditWord::getCategory, category)
                        .orderByDesc(AuditWord::getCreateTime)
                        .orderByDesc(AuditWord::getId));
        return PageResult.of(result);
    }

    @Transactional
    public AuditWord add(AuditWordDTO dto) {
        String word = dto.getWord() == null ? "" : dto.getWord().trim();
        if (word.isEmpty()) {
            throw new BizException("请输入违规词");
        }
        if (!CATEGORIES.contains(dto.getCategory())) {
            throw new BizException("违规词分类不合法");
        }
        Long duplicated = auditWordMapper.selectCount(new LambdaQueryWrapper<AuditWord>()
                .eq(AuditWord::getWord, word));
        if (duplicated != null && duplicated > 0) {
            throw new BizException("该违规词已存在");
        }
        AuditWord entity = new AuditWord();
        entity.setWord(word);
        entity.setCategory(dto.getCategory());
        auditWordMapper.insert(entity);
        auditWordFilter.reload();
        return auditWordMapper.selectById(entity.getId());
    }

    @Transactional
    public void delete(Long id) {
        AuditWord exists = auditWordMapper.selectById(id);
        if (exists == null) {
            throw new BizException("违规词不存在");
        }
        auditWordMapper.deleteById(id);
        auditWordFilter.reload();
    }
}
