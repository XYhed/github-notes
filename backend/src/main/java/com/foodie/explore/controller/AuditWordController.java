package com.foodie.explore.controller;

import com.foodie.explore.common.PageResult;
import com.foodie.explore.common.R;
import com.foodie.explore.dto.AuditWordDTO;
import com.foodie.explore.entity.AuditWord;
import com.foodie.explore.service.AuditWordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 评论违规词管理：后台增删词条后立即生效。
 */
@RestController
@RequestMapping("/api/admin/audit-words")
@RequiredArgsConstructor
public class AuditWordController {

    private final AuditWordService auditWordService;

    @GetMapping
    public R<PageResult<AuditWord>> page(@RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String category,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return R.ok(auditWordService.page(keyword, category, page, size));
    }

    @GetMapping("/categories")
    public R<List<String>> categories() {
        return R.ok(auditWordService.categories());
    }

    @PostMapping
    public R<AuditWord> add(@Valid @RequestBody AuditWordDTO dto) {
        return R.ok(auditWordService.add(dto));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        auditWordService.delete(id);
        return R.ok(null);
    }
}
