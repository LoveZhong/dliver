package com.express.controller;

import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.express.dto.Result;
import com.express.entity.Employee;
import com.express.service.EmployeeService;

import io.jsonwebtoken.Claims;

/**
 * 员工管理 Controller
 * 系统只有一个管理员(ADMIN)，管理员可管理所有员工(STAFF)
 */
@RestController
@RequestMapping("/api/employee")
public class EmployeeController {

    @Autowired
    private EmployeeService employeeService;

    /** 获取当前登录用户角色 */
    private String getCallerRole(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        return claims != null ? claims.get("role", String.class) : "STAFF";
    }

    /** 获取当前登录用户ID */
    private Long getCallerId(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        return claims != null ? claims.get("userId", Long.class) : 0L;
    }

    /** 权限检查：ADMIN可操作所有STAFF，不能操作其他ADMIN */
    private void checkManagePermission(Employee target, HttpServletRequest request) {
        String callerRole = getCallerRole(request);
        if ("ADMIN".equals(callerRole)) {
            // 管理员只能管理 STAFF，不能操作其他管理员账号
            if ("ADMIN".equals(target.getRole())) {
                throw new RuntimeException("无权限操作管理员账号");
            }
            return;
        }
        throw new RuntimeException("无权限执行此操作");
    }

    @GetMapping("/page")
    public Result<Page<Employee>> page(@RequestParam(defaultValue = "1") Integer page,
                                        @RequestParam(defaultValue = "10") Integer pageSize,
                                        @RequestParam(required = false) String keyword,
                                        HttpServletRequest request) {
        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(Employee::getUsername, keyword).or().like(Employee::getRealName, keyword);
        }
        // 普通员工只能看到自己
        String callerRole = getCallerRole(request);
        if ("STAFF".equals(callerRole)) {
            wrapper.eq(Employee::getId, getCallerId(request));
        }
        wrapper.orderByDesc(Employee::getCreateTime);
        return Result.success(employeeService.page(new Page<>(page, pageSize), wrapper));
    }

    @GetMapping("/{id}")
    public Result<Employee> getById(@PathVariable Long id) {
        Employee emp = employeeService.getById(id);
        if (emp == null) return Result.error("员工不存在");
        emp.setPassword(null);
        return Result.success(emp);
    }

    @PostMapping
    public Result<Void> create(@RequestBody Employee employee) {
        try {
            // 不允许通过接口创建管理员账号（系统只有一个）
            if ("ADMIN".equals(employee.getRole())) {
                return Result.error("系统只有一个管理员，不允许创建管理员账号");
            }
            employeeService.createEmployee(employee);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping
    public Result<Void> update(@RequestBody Employee employee, HttpServletRequest request) {
        // 先查出原记录做权限校验
        Employee existing = employeeService.getById(employee.getId());
        if (existing != null) {
            checkManagePermission(existing, request);
        }
        // 不允许将角色改为管理员
        if ("ADMIN".equals(employee.getRole())) {
            return Result.error("系统只有一个管理员，不允许修改角色为管理员");
        }
        employeeService.updateEmployee(employee);
        return Result.success();
    }

    @PutMapping("/toggle/{id}")
    public Result<Void> toggleStatus(@PathVariable Long id, HttpServletRequest request) {
        Employee target = employeeService.getById(id);
        if (target == null) return Result.error("员工不存在");
        // 不允许禁用自己
        if (target.getId().equals(getCallerId(request))) {
            return Result.error("不能禁用自己的账号");
        }
        checkManagePermission(target, request);
        employeeService.toggleStatus(id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Employee target = employeeService.getById(id);
        if (target == null) return Result.error("员工不存在");
        // 不允许删除自己
        if (target.getId().equals(getCallerId(request))) {
            return Result.error("不能删除自己的账号");
        }
        // 不允许删除管理员账号
        if ("ADMIN".equals(target.getRole())) {
            return Result.error("不能删除管理员账号");
        }
        checkManagePermission(target, request);
        employeeService.removeById(id);
        return Result.success();
    }

    /** 获取当前登录员工自己的信息 */
    @GetMapping("/profile")
    public Result<Employee> profile(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long userId = claims.get("userId", Long.class);
        Employee employee = employeeService.getById(userId);
        if (employee == null) return Result.error("用户不存在");
        employee.setPassword(null);
        return Result.success(employee);
    }

    /** 员工修改自己的信息 */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody Employee employee, HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long userId = claims.get("userId", Long.class);
        employee.setId(userId);
        employee.setRole(null);  // 不允许改角色
        employee.setStatus(null); // 不允许改状态
        employee.setPassword(null);
        employeeService.updateById(employee);
        return Result.success();
    }

    /** 员工修改自己的密码 */
    @PutMapping("/change-password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body, HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long userId = claims.get("userId", Long.class);
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        Employee employee = employeeService.getById(userId);
        if (employee == null) return Result.error("用户不存在");
        if (!new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().matches(oldPassword, employee.getPassword())) {
            return Result.error("原密码错误");
        }
        employee.setPassword(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(newPassword));
        employeeService.updateById(employee);
        return Result.success();
    }
}
