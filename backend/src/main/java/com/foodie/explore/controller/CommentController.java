package com.foodie.explore.controller;

import com.foodie.explore.common.PageResult;
import com.foodie.explore.common.R;
import com.foodie.explore.dto.CommentDTO;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.CommentService;
import com.foodie.explore.vo.CommentVO;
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

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    public R<PageResult<CommentVO>> page(@RequestParam Integer targetType,
                                         @RequestParam Long targetId,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size,
                                         @RequestParam(defaultValue = "desc") String sort) {
        return R.ok(commentService.page(targetType, targetId, page, size, sort, SecurityUtils.userId()));
    }

    @GetMapping("/mine")
    public R<PageResult<CommentVO>> mine(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return R.ok(commentService.pageMine(SecurityUtils.require().getId(), page, size));
    }

    @PostMapping
    public R<CommentVO> add(@Valid @RequestBody CommentDTO dto) {
        return R.ok(commentService.add(dto, SecurityUtils.require().getId()));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        commentService.delete(id, SecurityUtils.require().getId());
        return R.ok();
    }
}
