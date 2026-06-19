package com.express.controller;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.express.dto.Result;
import com.express.entity.Employee;
import com.express.entity.ExpressRecord;
import com.express.entity.Recipient;
import com.express.mapper.EmployeeMapper;
import com.express.mapper.ExpressRecordMapper;
import com.express.mapper.RecipientMapper;
import com.express.service.ExpressRecordService;

import io.jsonwebtoken.Claims;

/**
 * 系统运维控制器：数据备份、完整性校验
 */
@RestController
@RequestMapping("/api/system")
public class SystemController {

    @Autowired
    private ExpressRecordService expressRecordService;

    @Autowired
    private ExpressRecordMapper expressRecordMapper;

    @Autowired
    private EmployeeMapper employeeMapper;

    @Autowired
    private RecipientMapper recipientMapper;

    @Autowired
    private Environment env;

    /** 数据库备份目录（默认项目根目录下的backup文件夹） */
    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    /**
     * 数据库备份：执行mysqldump导出SQL文件
     * 仅管理员可用
     */
    @PostMapping("/backup")
    public Result<Map<String, Object>> backup(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        if (claims == null || !"ADMIN".equals(claims.get("role"))) {
            return Result.error(403, "仅管理员可执行数据备份");
        }

        Map<String, Object> result = new HashMap<>();
        try {
            // 从jdbc url中解析数据库信息
            // 格式: jdbc:mysql://host:3306/dbname?params
            String dbUrl = extractDbUrl();
            if (dbUrl == null) {
                return Result.error("无法解析数据库连接信息");
            }

            // 创建backup目录
            File backupDir = new File("backup");
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String fileName = "express_backup_" + timestamp + ".sql";
            String filePath = backupDir.getPath() + File.separator + fileName;

            // 执行mysqldump命令（从配置读取数据库连接信息）
            String dbUser = env.getProperty("spring.datasource.username", "root");
            String dbPass = env.getProperty("spring.datasource.password", "");
            ProcessBuilder pb = new ProcessBuilder(
                    "mysqldump", "--single-transaction", "--routines", "--triggers",
                    "-u", dbUser, "-p" + dbPass, dbUrl
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();

            // 读取输出并写入文件
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), "UTF-8"));
                 FileOutputStream fos = new FileOutputStream(filePath)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    fos.write((line + "\n").getBytes("UTF-8"));
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                return Result.error("备份失败，退出码：" + exitCode + "，请确认mysqldump在PATH中且密码正确");
            }

            File backupFile = new File(filePath);
            result.put("fileName", fileName);
            result.put("filePath", filePath);
            result.put("fileSize", formatFileSize(backupFile.length()));
            result.put("message", "备份成功");
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("备份异常: " + e.getMessage());
        }
    }

    /**
     * 数据完整性校验：检查孤儿记录和引用一致性
     * 仅管理员可用
     */
    @GetMapping("/integrity-check")
    public Result<Map<String, Object>> integrityCheck(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        if (claims == null || !"ADMIN".equals(claims.get("role"))) {
            return Result.error(403, "仅管理员可执行数据校验");
        }

        Map<String, Object> result = new HashMap<>();
        List<Map<String, String>> issues = new ArrayList<>();
        boolean passed = true;

        // 1. 检查快递记录中的入库操作人是否存在
        List<ExpressRecord> allRecords = expressRecordService.list(
                new LambdaQueryWrapper<ExpressRecord>().eq(ExpressRecord::getDeleted, 0));
        for (ExpressRecord r : allRecords) {
            if (r.getInboundOperatorId() != null) {
                Employee emp = employeeMapper.selectById(r.getInboundOperatorId());
                if (emp == null) {
                    Map<String, String> issue = new HashMap<>();
                    issue.put("type", "孤儿引用");
                    issue.put("table", "快递记录");
                    issue.put("id", String.valueOf(r.getId()));
                    issue.put("description", "快递" + r.getTrackingNumber() + "的入库操作人(ID:" + r.getInboundOperatorId() + ")不存在");
                    issues.add(issue);
                    passed = false;
                }
            }
        }

        // 2. 检查取件人关联是否有效
        for (ExpressRecord r : allRecords) {
            if (r.getRecipientId() != null) {
                Recipient rec = recipientMapper.selectById(r.getRecipientId());
                if (rec == null) {
                    Map<String, String> issue = new HashMap<>();
                    issue.put("type", "孤儿引用");
                    issue.put("table", "快递记录");
                    issue.put("id", String.valueOf(r.getId()));
                    issue.put("description", "快递" + r.getTrackingNumber() + "关联的取件人(ID:" + r.getRecipientId() + ")不存在");
                    issues.add(issue);
                    passed = false;
                }
            }
        }

        // 3. 检查已删除员工是否仍有未完成快递
        List<Employee> deletedEmployees = employeeMapper.selectList(
                new LambdaQueryWrapper<Employee>().eq(Employee::getStatus, 0));
        for (Employee emp : deletedEmployees) {
            long pendingCount = expressRecordMapper.selectCount(
                    new LambdaQueryWrapper<ExpressRecord>()
                            .eq(ExpressRecord::getInboundOperatorId, emp.getId())
                            .eq(ExpressRecord::getStatus, "PENDING")
                            .eq(ExpressRecord::getDeleted, 0));
            if (pendingCount > 0) {
                Map<String, String> issue = new HashMap<>();
                issue.put("type", "禁用员工待处理");
                issue.put("table", "员工");
                issue.put("id", String.valueOf(emp.getId()));
                issue.put("description", "禁用员工" + emp.getUsername() + "仍有" + pendingCount + "条待取件快递");
                issues.add(issue);
                // 不影响passed，仅作为警告
            }
        }

        result.put("passed", passed);
        result.put("issueCount", issues.size());
        result.put("issues", issues);
        result.put("checkTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        result.put("totalRecords", allRecords.size());
        return Result.success(result);
    }

    /** 获取备份文件列表 */
    @GetMapping("/backups")
    public Result<List<Map<String, Object>>> listBackups(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        if (claims == null || !"ADMIN".equals(claims.get("role"))) {
            return Result.error(403, "无权限");
        }

        List<Map<String, Object>> backups = new ArrayList<>();
        File backupDir = new File("backup");
        if (backupDir.exists() && backupDir.isDirectory()) {
            File[] files = backupDir.listFiles((dir, name) -> name.endsWith(".sql"));
            if (files != null) {
                for (File f : files) {
                    Map<String, Object> info = new HashMap<>();
                    info.put("name", f.getName());
                    info.put("size", formatFileSize(f.length()));
                    info.put("lastModified", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                            .format(new java.util.Date(f.lastModified())));
                    backups.add(info);
                }
            }
        }
        return Result.success(backups);
    }

    /** 下载备份文件 */
    @GetMapping("/backup/download/{fileName}")
    public void downloadBackup(@PathVariable String fileName, HttpServletResponse response) throws IOException {
        File file = new File("backup" + File.separator + fileName);
        if (!file.exists() || !file.getParentFile().getPath().equals(new File("backup").getPath())) {
            response.sendError(404, "文件不存在");
            return;
        }
        response.setContentType("application/octet-stream");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName);
        Files.copy(file.toPath(), response.getOutputStream());
    }

    private String extractDbUrl() {
        if (datasourceUrl == null || datasourceUrl.isEmpty()) return null;
        // jdbc:mysql://localhost:3306/express_delivery?...
        int start = datasourceUrl.indexOf("://") + 3;
        int end = datasourceUrl.indexOf("?");
        if (end < 0) end = datasourceUrl.length();
        String hostPortDb = datasourceUrl.substring(start, end);
        // 去掉host:port部分，只保留数据库名
        int lastSlash = hostPortDb.lastIndexOf("/");
        if (lastSlash >= 0) {
            return hostPortDb.substring(lastSlash + 1);
        }
        return hostPortDb;
    }

    private String formatFileSize(long size) {
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
        return String.format("%.1f MB", size / (1024.0 * 1024));
    }
}
