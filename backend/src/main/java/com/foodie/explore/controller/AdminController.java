package com.foodie.explore.controller;

import com.foodie.explore.common.PageResult;
import com.foodie.explore.common.R;
import com.foodie.explore.dto.AuditDTO;
import com.foodie.explore.dto.CategoryDTO;
import com.foodie.explore.dto.DishDTO;
import com.foodie.explore.dto.FilterOptionDTO;
import com.foodie.explore.dto.ShopDTO;
import com.foodie.explore.entity.Category;
import com.foodie.explore.entity.Dish;
import com.foodie.explore.entity.FilterOption;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.CategoryService;
import com.foodie.explore.service.CommentService;
import com.foodie.explore.service.CreatorService;
import com.foodie.explore.service.FilterOptionService;
import com.foodie.explore.service.NoteService;
import com.foodie.explore.service.ShopService;
import com.foodie.explore.service.StatsService;
import com.foodie.explore.service.UserService;
import com.foodie.explore.vo.CommentVO;
import com.foodie.explore.vo.CreatorApplyVO;
import com.foodie.explore.vo.NoteVO;
import com.foodie.explore.vo.ShopVO;
import com.foodie.explore.vo.UserVO;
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
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final ShopService shopService;
    private final NoteService noteService;
    private final CommentService commentService;
    private final CreatorService creatorService;
    private final CategoryService categoryService;
    private final FilterOptionService filterOptionService;
    private final StatsService statsService;

    @GetMapping("/stats")
    public R<Map<String, Object>> stats(@RequestParam(defaultValue = "7") int days) {
        return R.ok(statsService.admin(days));
    }

    // ---------------- 用户管理 ----------------

    @GetMapping("/users")
    public R<PageResult<UserVO>> users(@RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String role,
                                       @RequestParam(required = false) Integer status) {
        return R.ok(userService.adminPage(page, size, keyword, role, status));
    }

    @PutMapping("/users/{id}/status")
    public R<Void> changeUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        userService.changeStatus(id, body.get("status"));
        return R.ok();
    }

    @PutMapping("/users/{id}/password")
    public R<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        userService.resetPassword(id, body.get("password"));
        return R.ok();
    }

    @PutMapping("/users/{id}/role")
    public R<Void> changeUserRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        userService.changeRole(id, body.get("role"), body.get("reason"));
        return R.ok();
    }

    // ---------------- 店铺与菜品管理 ----------------

    @GetMapping("/shops")
    public R<PageResult<ShopVO>> shops(@RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Long categoryId,
                                       @RequestParam(required = false) Integer status) {
        return R.ok(shopService.adminPage(page, size, keyword, categoryId, status));
    }

    @PostMapping("/shops")
    public R<ShopVO> createShop(@Valid @RequestBody ShopDTO dto) {
        return R.ok(shopService.create(dto, SecurityUtils.require().getId()));
    }

    @PutMapping("/shops/{id}")
    public R<ShopVO> updateShop(@PathVariable Long id, @Valid @RequestBody ShopDTO dto) {
        return R.ok(shopService.update(id, dto));
    }

    @DeleteMapping("/shops/{id}")
    public R<Void> deleteShop(@PathVariable Long id) {
        shopService.delete(id);
        return R.ok();
    }

    @PutMapping("/shops/{id}/status")
    public R<Void> changeShopStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        shopService.changeStatus(id, body.get("status"));
        return R.ok();
    }

    @PostMapping("/shops/{shopId}/dishes")
    public R<Dish> saveDish(@PathVariable Long shopId, @Valid @RequestBody DishDTO dto) {
        return R.ok(shopService.saveDish(shopId, dto));
    }

    @DeleteMapping("/dishes/{dishId}")
    public R<Void> deleteDish(@PathVariable Long dishId) {
        shopService.deleteDish(dishId);
        return R.ok();
    }

    @PutMapping("/dishes/{dishId}/status")
    public R<Void> updateDishStatus(@PathVariable Long dishId, @RequestParam Integer status) {
        shopService.updateDishStatus(dishId, status);
        return R.ok();
    }

    // ---------------- 探店内容审核 ----------------

    @GetMapping("/shop-note-stats")
    public R<List<Map<String, Object>>> shopNoteStats() {
        return R.ok(noteService.shopNoteStats());
    }

    @GetMapping("/notes")
    public R<PageResult<NoteVO>> notes(@RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size,
                                       @RequestParam(required = false) Integer status,
                                       @RequestParam(required = false) Integer type,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Long userId,
                                       @RequestParam(required = false) Long shopId) {
        return R.ok(noteService.adminPage(page, size, status, type, keyword, userId, shopId));
    }

    @PutMapping("/notes/{id}/audit")
    public R<Void> auditNote(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        noteService.audit(id, dto);
        return R.ok();
    }

    @PutMapping("/notes/{id}/offline")
    public R<Void> offlineNote(@PathVariable Long id) {
        AuditDTO dto = new AuditDTO();
        dto.setStatus(3);
        dto.setAuditRemark("平台下架");
        noteService.audit(id, dto);
        return R.ok();
    }

    @PutMapping("/notes/{id}/online")
    public R<Void> onlineNote(@PathVariable Long id) {
        AuditDTO dto = new AuditDTO();
        dto.setStatus(1);
        dto.setAuditRemark("平台重新上架");
        noteService.audit(id, dto);
        return R.ok();
    }

    // ---------------- 评论管理 ----------------

    @GetMapping("/comments")
    public R<PageResult<CommentVO>> comments(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) Integer targetType,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) Long userId) {
        return R.ok(commentService.adminPage(page, size, status, targetType, keyword, userId));
    }

    @PutMapping("/comments/{id}/status")
    public R<Void> changeCommentStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object status = body.get("status");
        commentService.changeStatus(id,
                status instanceof Number ? ((Number) status).intValue() : null,
                body.get("remark") instanceof String ? (String) body.get("remark") : null);
        return R.ok();
    }

    // ---------------- 创作者资质审核 ----------------

    @GetMapping("/creator-applies")
    public R<PageResult<CreatorApplyVO>> creatorApplies(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) String keyword) {
        return R.ok(creatorService.page(page, size, status, keyword));
    }

    @PutMapping("/creator-applies/{id}/audit")
    public R<Void> auditCreatorApply(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        creatorService.audit(id, dto, SecurityUtils.require().getId());
        return R.ok();
    }

    // ---------------- 菜系分类管理 ----------------

    @GetMapping("/categories")
    public R<List<Category>> categories() {
        return R.ok(categoryService.list(false));
    }

    @PostMapping("/categories")
    public R<Category> createCategory(@Valid @RequestBody CategoryDTO dto) {
        return R.ok(categoryService.save(dto));
    }

    @PutMapping("/categories/{id}")
    public R<Category> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryDTO dto) {
        dto.setId(id);
        return R.ok(categoryService.save(dto));
    }

    @DeleteMapping("/categories/{id}")
    public R<Void> deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
        return R.ok();
    }

    // ---------------- 区域 / 人均价格 / 热门推荐管理 ----------------

    @GetMapping("/filters")
    public R<List<FilterOption>> filters(@RequestParam(required = false) String type) {
        return R.ok(filterOptionService.list(type, false));
    }

    @PostMapping("/filters")
    public R<FilterOption> createFilter(@Valid @RequestBody FilterOptionDTO dto) {
        dto.setId(null);
        return R.ok(filterOptionService.save(dto));
    }

    @PutMapping("/filters/{id}")
    public R<FilterOption> updateFilter(@PathVariable Long id, @Valid @RequestBody FilterOptionDTO dto) {
        dto.setId(id);
        return R.ok(filterOptionService.save(dto));
    }

    @DeleteMapping("/filters/{id}")
    public R<Void> deleteFilter(@PathVariable Long id) {
        filterOptionService.delete(id);
        return R.ok();
    }
}
