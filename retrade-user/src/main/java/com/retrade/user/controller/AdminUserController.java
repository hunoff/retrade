package com.retrade.user.controller;

import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.domain.Result;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.user.dto.AdminUserVO;
import com.retrade.user.dto.UserStatusUpdateRequest;
import com.retrade.user.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台用户管理接口（M1 步骤 7）。
 *
 * <p>路径前缀 {@code /api/v1/admin/users}，需 Bearer 令牌。M1 阶段管理员接口暂挂 C2C 登录态，
 * 由 {@code @AuthenticationPrincipal Long memberId} 取操作者；真实平台管理员角色与权限门禁由 M4 拆
 * {@code retrade-admin} 时接入 RuoYi sys_user。</p>
 */
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    /** 用户分页列表（脱敏），支持关键字 / 状态过滤 */
    @GetMapping
    public Result<PageVO<AdminUserVO>> list(@AuthenticationPrincipal Long adminId,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "20") int size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Integer status) {
        return Result.success(userService.listUsers(adminId, page, size, keyword, status));
    }

    /** 封禁 / 解禁用户：status 0 禁用 / 1 正常 */
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@AuthenticationPrincipal Long adminId,
                                     @PathVariable Long id,
                                     @RequestBody UserStatusUpdateRequest request) {
        if (request == null || request.getStatus() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "status 不能为空");
        }
        userService.updateUserStatus(adminId, id, request.getStatus());
        return Result.success();
    }
}
