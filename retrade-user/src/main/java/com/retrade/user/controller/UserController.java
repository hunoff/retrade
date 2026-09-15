package com.retrade.user.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.Result;
import com.retrade.user.dto.AddressRequest;
import com.retrade.user.dto.CreditVO;
import com.retrade.user.dto.UpdateProfileRequest;
import com.retrade.user.dto.UserAddressVO;
import com.retrade.user.dto.UserVO;
import com.retrade.user.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 用户资料与地址接口（《P0 接口契约》§3，步骤 4）。
 *
 * <p>路径前缀 {@code /api/v1/users}；全部端点需携带 {@code Authorization: Bearer <accessToken>}，
 * 由 {@code JwtAuthFilter} 校验并把 memberId 注入 SecurityContext，
 * 因此控制器用 {@code @AuthenticationPrincipal Long memberId} 直接取当前用户。</p>
 */
@Tag(name = "用户 User", description = "用户资料与收货地址管理接口")
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** 当前用户资料（phone/email 脱敏） */
    @GetMapping("/me")
    public Result<UserVO> me(@AuthenticationPrincipal Long memberId) {
        return Result.success(userService.getProfile(memberId));
    }

    /** 更新资料（nickname/intro/avatar 均为可选，传空表示不更新该项） */
    @PatchMapping("/me")
    public Result<UserVO> updateMe(@AuthenticationPrincipal Long memberId,
                                   @RequestBody UpdateProfileRequest request) {
        return Result.success(userService.updateProfile(memberId, request));
    }

    /** 上传头像（≤5MB，jpg/png/webp/gif）；M1 返回模拟地址，步骤 6 接 MinIO */
    @PostMapping("/avatar")
    public Result<Map<String, String>> uploadAvatar(@AuthenticationPrincipal Long memberId,
                                                    @RequestParam("file") MultipartFile file) {
        return Result.success(Map.of("url", userService.uploadAvatar(memberId, file)));
    }

    /** 地址列表（默认地址优先） */
    @GetMapping("/addresses")
    public Result<List<UserAddressVO>> listAddresses(@AuthenticationPrincipal Long memberId) {
        return Result.success(userService.listAddresses(memberId));
    }

    /** 地址详情（仅本人） */
    @GetMapping("/addresses/{id}")
    public Result<UserAddressVO> getAddress(@AuthenticationPrincipal Long memberId,
                                            @PathVariable Long id) {
        return Result.success(userService.getAddressDetail(memberId, id));
    }

    /** 新增地址（isDefault=1 时自动顶掉旧默认） */
    @PostMapping("/addresses")
    public Result<UserAddressVO> createAddress(@AuthenticationPrincipal Long memberId,
                                               @RequestBody AddressRequest request) {
        Long newId = userService.createAddress(memberId, request);
        return Result.success(userService.getAddressDetail(memberId, newId));
    }

    /** 更新地址（仅本人） */
    @PutMapping("/addresses/{id}")
    public Result<UserAddressVO> updateAddress(@AuthenticationPrincipal Long memberId,
                                               @PathVariable Long id,
                                               @RequestBody AddressRequest request) {
        return Result.success(userService.updateAddress(memberId, id, request));
    }

    /** 删除地址（软删，仅本人） */
    @DeleteMapping("/addresses/{id}")
    public Result<Void> deleteAddress(@AuthenticationPrincipal Long memberId,
                                      @PathVariable Long id) {
        userService.deleteAddress(memberId, id);
        return Result.success();
    }

    /** 设为默认地址（仅本人） */
    @PatchMapping("/addresses/{id}/default")
    public Result<Void> setDefaultAddress(@AuthenticationPrincipal Long memberId,
                                          @PathVariable Long id) {
        userService.setDefaultAddress(memberId, id);
        return Result.success();
    }

    /** 当前信用分与流水（M1 流水固定为空列表） */
    @Operation(summary = "获取信用分与流水")
    @GetMapping("/credit")
    public Result<CreditVO> credit(@AuthenticationPrincipal Long memberId) {
        return Result.success(userService.getCredit(memberId));
    }
}
