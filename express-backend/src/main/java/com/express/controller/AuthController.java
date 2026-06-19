package com.express.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.express.dto.LoginDTO;
import com.express.dto.LoginResult;
import com.express.dto.Result;
import com.express.entity.Employee;
import com.express.entity.PasswordResetRequest;
import com.express.entity.Recipient;
import com.express.service.EmployeeService;
import com.express.service.OperationLogService;
import com.express.service.PasswordResetRequestService;
import com.express.service.RecipientService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

@RestController
@RequestMapping("/api")
public class AuthController {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private RecipientService recipientService;

    @Autowired
    private OperationLogService operationLogService;

    @Autowired
    private PasswordResetRequestService passwordResetRequestService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${admin.default-password:123456}")
    private String defaultResetPassword;

    // ==================== 登录（支持角色选择） ====================

    /**
     * 统一登录：先同时检查两个表的账号密码，再决定直接登录还是返回角色选择
     * 核心逻辑：同一手机号可能同时存在于员工表和取件人表
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginDTO loginDTO, HttpServletRequest request) {
        String username = loginDTO.getUsername();
        String password = loginDTO.getPassword();
        String selectedRole = loginDTO.getSelectedRole(); // 前端选择的角色（第二次请求时携带）

        // ===== 第一步：同时检查两个表的账号密码 =====
        boolean empOk = false;
        LoginResult empResult = null;
        try {
            empResult = employeeService.login(username, password);
            empOk = true;
        } catch (Exception e) {
            // 员工表登录失败（账号不存在或密码错误）
        }

        boolean recOk = false;
        LoginResult recResult = null;
        try {
            recResult = recipientService.login(username, password);
            recOk = true;
        } catch (Exception e) {
            // 取件人表登录失败
        }

        // 两个表都失败 → 账号或密码错误
        if (!empOk && !recOk) {
            return Result.error("账号或密码错误");
        }

        // ===== 第二步：判断是否需要角色选择 =====
        List<String> availableRoles = new ArrayList<>();
        if (empOk) availableRoles.add(empResult.getRole());
        if (recOk) availableRoles.add(recResult.getRole());

        // 只有一个角色可用 → 直接返回token（无需选择）
        if (availableRoles.size() == 1) {
            return buildLoginResponse(empOk ? empResult : recResult);
        }

        // 有多个角色可用 → 判断是否已选择了角色
        if (selectedRole != null && !selectedRole.isEmpty()) {
            // 前端已选了角色，按选择登录
            if ("STAFF".equals(selectedRole) || "ADMIN".equals(selectedRole)) {
                if (empOk) return buildLoginResponse(empResult);
                return Result.error("该账号不是员工身份");
            }
            if ("PICKUP_USER".equals(selectedRole)) {
                if (recOk) return buildLoginResponse(recResult);
                return Result.error("该账号不是取件人身份");
            }
        }

        // 多个角色可用但前端没选 → 返回角色选择信息
        Map<String, Object> data = new HashMap<>();
        data.put("needSelectRole", true);
        data.put("availableRoles", availableRoles);
        data.put("message", "该账号存在多个身份，请选择要使用的身份登录");
        return Result.success(data);
    }

    /** 构建统一的登录成功响应 */
    private Result<Map<String, Object>> buildLoginResponse(LoginResult result) {
        String logType = "PICKUP_USER".equals(result.getRole()) ? "取件人登录" : "用户登录";
        operationLogService.log(getUserIdFromToken(result.getToken()), result.getUsername(),
                logType, result.getRealName() + " 登录系统", null);

        Map<String, Object> data = new HashMap<>();
        data.put("token", result.getToken());
        data.put("userId", result.getUserId());
        data.put("username", result.getUsername());
        data.put("realName", result.getRealName());
        data.put("role", result.getRole());
        data.put("roles", Collections.singletonList(result.getRole()));
        return Result.success(data);
    }

    // ==================== 注册（手机号为主键，同号可注册两种角色） ====================

    /** 自注册：以手机号为唯一标识，同一手机号可同时注册为员工和取件人 */
    @PostMapping("/register")
    public Result<Void> register(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        String password = body.get("password");
        String realName = body.get("realName");
        String role = body.get("role"); // STAFF 或 PICKUP_USER

        // 校验必填项
        if (phone == null || phone.trim().isEmpty()) {
            return Result.error("请输入手机号");
        }
        phone = phone.trim();
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error("手机号格式不正确");
        }
        if (password == null || password.length() < 6) {
            return Result.error("密码长度不能少于6位");
        }
        if (role == null || (!"STAFF".equals(role) && !"PICKUP_USER".equals(role))) {
            return Result.error("请选择注册类型");
        }

        // 同一手机号在同一角色表中只能注册一次（允许跨表重复）
        if ("STAFF".equals(role)) {
            long count = employeeService.count(
                new LambdaQueryWrapper<Employee>().eq(Employee::getPhone, phone));
            if (count > 0) {
                return Result.error("此手机号已注册为员工账号，如需找回密码请联系管理员");
            }
        } else {
            long count = recipientService.count(
                new LambdaQueryWrapper<Recipient>().eq(Recipient::getPhone, phone));
            if (count > 0) {
                return Result.error("此手机号已注册为取件人账号，如需找回密码请联系管理员");
            }
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String encodedPassword = encoder.encode(password);

        if ("STAFF".equals(role)) {
            Employee employee = new Employee();
            employee.setUsername(phone); // 手机号作为账号
            employee.setPassword(encodedPassword);
            employee.setRealName(realName != null ? realName.trim() : "");
            employee.setPhone(phone);
            employee.setRole("STAFF");
            employee.setStatus(1);
            employee.setDeleted(0);
            employeeService.save(employee);
        } else {
            Recipient recipient = new Recipient();
            recipient.setUsername(phone); // 手机号作为账号
            recipient.setPassword(encodedPassword);
            recipient.setRealName(realName != null ? realName.trim() : "");
            recipient.setPhone(phone);
            recipient.setStatus(1);
            recipient.setDeleted(0);
            recipientService.save(recipient);
        }

        return Result.success();
    }

    // ==================== 密码重置请求 ====================

    /** 用户提交密码重置请求（发送给管理员审批） */
    @PostMapping("/password-reset/request")
    public Result<Void> requestPasswordReset(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        String userType = body.get("userType"); // STAFF 或 PICKUP_USER
        String reason = body.get("reason");

        if (phone == null || phone.trim().isEmpty()) {
            return Result.error("请输入手机号");
        }
        if (userType == null || (!"STAFF".equals(userType) && !"PICKUP_USER".equals(userType))) {
            return Result.error("请选择账号类型");
        }

        // 验证手机号对应的账号确实存在
        boolean exists = false;
        if ("STAFF".equals(userType)) {
            exists = employeeService.count(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getPhone, phone)) > 0;
        } else {
            exists = recipientService.count(new LambdaQueryWrapper<Recipient>()
                .eq(Recipient::getPhone, phone)) > 0;
        }
        if (!exists) {
            return Result.error("该手机号未注册" + ("STAFF".equals(userType) ? "员工" : "取件人") + "账号");
        }

        // 检查是否有未处理的请求
        long pendingCount = passwordResetRequestService.count(
            new LambdaQueryWrapper<PasswordResetRequest>()
                .eq(PasswordResetRequest::getPhone, phone)
                .eq(PasswordResetRequest::getUserType, userType)
                .eq(PasswordResetRequest::getStatus, "PENDING"));
        if (pendingCount > 0) {
            return Result.error("您已提交过密码重置申请，请等待管理员处理");
        }

        PasswordResetRequest req = new PasswordResetRequest();
        req.setPhone(phone);
        req.setUserType(userType);
        req.setReason(reason != null ? reason : "");
        req.setStatus("PENDING");
        passwordResetRequestService.save(req);

        return Result.success();
    }

    /** 管理员查看待处理的密码重置请求列表 */
    @GetMapping("/password-reset/requests")
    public Result<List<PasswordResetRequest>> getResetRequests(
            @RequestParam(defaultValue = "PENDING") String status,
            HttpServletRequest request) {
        checkAdmin(request);
        LambdaQueryWrapper<PasswordResetRequest> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            wrapper.eq(PasswordResetRequest::getStatus, status);
        }
        wrapper.orderByDesc(PasswordResetRequest::getCreateTime);
        return Result.success(passwordResetRequestService.list(wrapper));
    }

    /** 管理员审批密码重置：自动重置为默认密码 */
    @PutMapping("/password-reset/approve/{id}")
    public Result<Void> approveReset(@PathVariable Long id,
                                      HttpServletRequest request) {
        checkAdmin(request);

        PasswordResetRequest req = passwordResetRequestService.getById(id);
        if (req == null) {
            return Result.error("重置请求不存在");
        }
        if (!"PENDING".equals(req.getStatus())) {
            return Result.error("该请求已处理");
        }

        // 默认重置密码（可通过配置修改）
        String newPassword = defaultResetPassword;
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String encodedPassword = encoder.encode(newPassword);

        // 更新对应表的密码
        if ("STAFF".equals(req.getUserType())) {
            LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<Employee>()
                .eq(Employee::getPhone, req.getPhone());
            Employee emp = employeeService.getOne(wrapper);
            if (emp != null) {
                emp.setPassword(encodedPassword);
                employeeService.updateById(emp);
            }
        } else {
            LambdaQueryWrapper<Recipient> wrapper = new LambdaQueryWrapper<Recipient>()
                .eq(Recipient::getPhone, req.getPhone());
            Recipient rec = recipientService.getOne(wrapper);
            if (rec != null) {
                rec.setPassword(encodedPassword);
                recipientService.updateById(rec);
            }
        }

        // 标记请求已处理
        req.setStatus("APPROVED");
        req.setNewPassword(encodedPassword);
        Claims claims = (Claims) request.getAttribute("claims");
        req.setAdminId(claims.get("userId", Long.class));
        req.setAdminName(claims.get("username", String.class));
        passwordResetRequestService.updateById(req);

        return Result.success();
    }

    /** 管理员拒绝密码重置请求 */
    @PutMapping("/password-reset/reject/{id}")
    public Result<Void> rejectReset(@PathVariable Long id, HttpServletRequest request) {
        checkAdmin(request);
        PasswordResetRequest req = passwordResetRequestService.getById(id);
        if (req == null || !"PENDING".equals(req.getStatus())) {
            return Result.error("请求不存在或已处理");
        }
        req.setStatus("REJECTED");
        passwordResetRequestService.updateById(req);
        return Result.success();
    }

    @GetMapping("/user/info")
    public Result<Object> getUserInfo(HttpServletRequest request) {
        Object claims = request.getAttribute("claims");
        return Result.success(claims);
    }

    /** 从JWT令牌中解析用户ID */
    private Long getUserIdFromToken(String token) {
        try {
            Claims claims = Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token).getBody();
            return claims.get("userId", Long.class);
        } catch (Exception e) {
            return 0L;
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
