package com.foodie.explore.controller;

import com.foodie.explore.common.PageResult;
import com.foodie.explore.common.R;
import com.foodie.explore.dto.NoteDTO;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.NoteService;
import com.foodie.explore.vo.NoteVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    @GetMapping
    public R<PageResult<NoteVO>> page(@RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int size,
                                      @RequestParam(required = false) Long shopId,
                                      @RequestParam(required = false) Long userId,
                                      @RequestParam(required = false) Integer type,
                                      @RequestParam(required = false) String tag,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(defaultValue = "latest") String sort,
                                      @RequestParam(required = false) String authorRole) {
        return R.ok(noteService.page(page, size, shopId, userId, type, tag, keyword, sort, authorRole,
                SecurityUtils.userId()));
    }

    @GetMapping("/recommend")
    public R<List<NoteVO>> recommend(@RequestParam(defaultValue = "6") int limit) {
        return R.ok(noteService.recommend(limit));
    }

    @GetMapping("/{id}")
    public R<NoteVO> detail(@PathVariable Long id) {
        return R.ok(noteService.detail(id, SecurityUtils.userId()));
    }

    @PostMapping
    public R<NoteVO> create(@Valid @RequestBody NoteDTO dto) {
        return R.ok(noteService.create(dto, SecurityUtils.require().getId()));
    }

    @PutMapping("/{id}")
    public R<NoteVO> update(@PathVariable Long id, @Valid @RequestBody NoteDTO dto) {
        return R.ok(noteService.update(id, dto, SecurityUtils.require().getId()));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        noteService.delete(id, SecurityUtils.require().getId());
        return R.ok();
    }

    @PostMapping("/{id}/like")
    public R<Boolean> like(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean like) {
        return R.ok(noteService.like(id, SecurityUtils.require().getId(), like));
    }

    @PostMapping("/{id}/favorite")
    public R<Boolean> favorite(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean favorite) {
        return R.ok(noteService.favorite(id, SecurityUtils.require().getId(), favorite));
    }
}
