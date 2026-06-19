package com.express.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.express.dto.Result;
import com.express.entity.Recipient;
import com.express.service.RecipientService;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 取件人 Controller（管理员管理取件人 + 取件人自助操作）
 */
@RestController
@RequestMapping("/api/recipient")
public class RecipientController {

    @Autowired
    private RecipientService recipientService;

    // ==================== 管理员功能 ====================

    /** 分页查询取件人列表（仅管理员） */
    @GetMapping("/page")
    public Result<Page<Recipient>> page(@RequestParam(defaultValue = "1") Integer page,
                                         @RequestParam(defaultValue = "10") Integer pageSize,
                                         @RequestParam(required = false) String keyword,
                                         HttpServletRequest request) {
        checkAdmin(request);
        LambdaQueryWrapper<Recipient> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(Recipient::getUsername, keyword)
                   .or().like(Recipient::getRealName, keyword)
                   .or().like(Recipient::getPhone, keyword);
        }
        wrapper.orderByDesc(Recipient::getCreateTime);
        return Result.success(recipientService.page(new Page<>(page, pageSize), wrapper));
    }

    /** 创建取件人（管理员） */
    @PostMapping
    public Result<Void> create(@RequestBody Recipient recipient, HttpServletRequest request) {
        checkAdmin(request);
        try {
            recipientService.createRecipient(recipient);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /** 更新取件人（管理员） */
    @PutMapping
    public Result<Void> update(@RequestBody Recipient recipient, HttpServletRequest request) {
        checkAdmin(request);
        recipientService.updateRecipient(recipient);
        return Result.success();
    }

    /** 切换启用/禁用状态（管理员） */
    @PutMapping("/toggle/{id}")
    public Result<Void> toggleStatus(@PathVariable Long id, HttpServletRequest request) {
        checkAdmin(request);
        recipientService.toggleStatus(id);
        return Result.success();
    }

    /** 删除取件人（管理员） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        checkAdmin(request);
        recipientService.removeById(id);
        return Result.success();
    }

    // ==================== 取件人自助功能 ====================

    /** 取件人查看自己的信息 */
    @GetMapping("/profile")
    public Result<Recipient> profile(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long userId = claims.get("userId", Long.class);
        Recipient recipient = recipientService.getById(userId);
        // 安全起见不返回密码
        if (recipient != null) {
            recipient.setPassword(null);
        }
        return Result.success(recipient);
    }

    /** 取件人修改自己的信息（仅允许修改姓名） */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody Map<String, String> params, HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long userId = claims.get("userId", Long.class);
        Recipient recipient = recipientService.getById(userId);
        if (recipient == null) {
            return Result.error("用户不存在");
        }
        String realName = params.get("realName");
        if (realName != null && !realName.trim().isEmpty()) {
            recipient.setRealName(realName.trim());
        }
        // 禁止通过此接口修改其他字段（role/status/password/phone等）
        recipientService.updateById(recipient);
        return Result.success();
    }

    /** 取件人修改自己的密码 */
    @PutMapping("/change-password")
    public Result<Void> changePassword(@RequestBody Map<String, String> params, HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long userId = claims.get("userId", Long.class);
        try {
            recipientService.changePassword(userId, params.get("oldPassword"), params.get("newPassword"));
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /** 角色校验：仅管理员可访问 */
    private void checkAdmin(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        String role = claims.get("role", String.class);
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("无权限访问，仅管理员可操作");
        }
    }
}