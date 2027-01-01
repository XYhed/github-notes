package com.foodie.explore.controller;

import com.foodie.explore.common.PageResult;
import com.foodie.explore.common.R;
import com.foodie.explore.dto.PasswordDTO;
import com.foodie.explore.dto.ProfileDTO;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.CommentService;
import com.foodie.explore.service.RoleNoticeService;
import com.foodie.explore.service.UserService;
import com.foodie.explore.vo.CommentVO;
import com.foodie.explore.vo.CreatorVO;
import com.foodie.explore.vo.NoteVO;
import com.foodie.explore.vo.RoleNoticeVO;
import com.foodie.explore.vo.ShopVO;
import com.foodie.explore.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CommentService commentService;
    private final RoleNoticeService roleNoticeService;

    @GetMapping("/me")
    public R<UserVO> me() {
        return R.ok(userService.profile(SecurityUtils.require().getId()));
    }

    /**
     * 角色变更提示：unread 用于登录后弹窗，lastDemote 用于创作者申请页展示降级原因。
     */
    @GetMapping("/me/role-notice")
    public R<Map<String, Object>> roleNotice() {
        Long userId = SecurityUtils.require().getId();
        Map<String, Object> result = new HashMap<>();
        RoleNoticeVO unread = roleNoticeService.latestUnread(userId);
        result.put("unread", unread);
        result.put("lastDemote", roleNoticeService.latestDemote(userId));
        return R.ok(result);
    }

    @PostMapping("/me/role-notice/ack")
    public R<Void> ackRoleNotice() {
        roleNoticeService.markRead(SecurityUtils.require().getId());
        return R.ok();
    }

    @PutMapping("/me")
    public R<UserVO> updateProfile(@Valid @RequestBody ProfileDTO dto) {
        return R.ok(userService.updateProfile(SecurityUtils.require().getId(), dto));
    }

    @PutMapping("/me/password")
    public R<Void> changePassword(@Valid @RequestBody PasswordDTO dto) {
        userService.changePassword(SecurityUtils.require().getId(), dto);
        return R.ok();
    }

    @GetMapping("/me/notes")
    public R<PageResult<NoteVO>> myNotes(@RequestParam(required = false) Integer status,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return R.ok(userService.myNotes(SecurityUtils.require().getId(), status, page, size));
    }

    @GetMapping("/me/favorites/shops")
    public R<PageResult<ShopVO>> favoriteShops(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return R.ok(userService.favoriteShops(SecurityUtils.require().getId(), page, size));
    }

    @GetMapping("/me/favorites/notes")
    public R<PageResult<NoteVO>> favoriteNotes(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return R.ok(userService.favoriteNotes(SecurityUtils.require().getId(), page, size));
    }

    @GetMapping("/me/comments")
    public R<PageResult<CommentVO>> myComments(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return R.ok(commentService.pageMine(SecurityUtils.require().getId(), page, size));
    }

    @GetMapping("/me/likes/notes")
    public R<PageResult<NoteVO>> likedNotes(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return R.ok(userService.likedNotes(SecurityUtils.require().getId(), page, size));
    }

    /**
     * 公开的认证创作者列表，用于首页创作者板块。
     */
    @GetMapping("/creators")
    public R<List<CreatorVO>> creators(@RequestParam(defaultValue = "6") int limit) {
        return R.ok(userService.creators(limit));
    }

    /**
     * 公开的用户主页信息（不含账号敏感字段）。
     */
    @GetMapping("/{id}")
    public R<UserVO> detail(@PathVariable Long id) {
        UserVO vo = userService.profile(id);
        return R.ok(vo);
    }
}
