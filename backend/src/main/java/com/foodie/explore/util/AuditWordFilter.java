package com.foodie.explore.util;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.foodie.explore.entity.AuditWord;
import com.foodie.explore.mapper.AuditWordMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 评论违规词自动审核：命中任一违规词的评论先转入待审核（status=0），由后台二次审核。
 * 词库存储在 audit_word 表，后台增删后立即刷新内存缓存。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditWordFilter {

    private final AuditWordMapper auditWordMapper;
    private final Set<String> words = ConcurrentHashMap.newKeySet();

    @PostConstruct
    public void init() {
        reload();
    }

    /**
     * 从数据库重新加载违规词（后台增删词后调用）。
     */
    public void reload() {
        List<AuditWord> list = auditWordMapper.selectList(new LambdaQueryWrapper<AuditWord>());
        words.clear();
        for (AuditWord item : list) {
            if (item.getWord() != null && !item.getWord().isBlank()) {
                words.add(item.getWord().trim().toLowerCase(Locale.ROOT));
            }
        }
        log.info("违规词库加载完成，共 {} 条", words.size());
    }

    /**
     * 是否命中违规词（忽略大小写与空白字符）。
     */
    public boolean contains(String content) {
        if (content == null || content.isBlank()) {
            return false;
        }
        String text = content.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
