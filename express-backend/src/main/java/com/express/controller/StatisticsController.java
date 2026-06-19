package com.express.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.express.dto.Result;
import com.express.entity.Employee;
import com.express.entity.ExpressRecord;
import com.express.entity.OperationLog;
import com.express.service.EmployeeService;
import com.express.service.ExpressCompanyService;
import com.express.service.ExpressRecordService;
import com.express.service.OperationLogService;
import com.express.service.SystemConfigService;

import io.jsonwebtoken.Claims;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    @Autowired
    private ExpressRecordService expressRecordService;

    @Autowired
    private ExpressCompanyService expressCompanyService;

    @Autowired
    private OperationLogService operationLogService;

    @Autowired
    private SystemConfigService systemConfigService;

    @Autowired
    private EmployeeService employeeService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Map<String, Object> data = new HashMap<>();

        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        long todayInbound = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                .between(ExpressRecord::getInboundTime, todayStart, todayEnd));
        long todayPickup = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                .between(ExpressRecord::getPickupTime, todayStart, todayEnd));

        LocalDateTime monthStart = LocalDateTime.of(LocalDate.now().withDayOfMonth(1), LocalTime.MIN);
        long monthInbound = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                .ge(ExpressRecord::getInboundTime, monthStart));
        long monthPickup = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                .ge(ExpressRecord::getPickupTime, monthStart));

        long totalPending = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                .eq(ExpressRecord::getStatus, "PENDING"));

        String timeoutDaysStr = systemConfigService.getConfigValue("timeout_days");
        int timeoutDays = timeoutDaysStr != null ? Integer.parseInt(timeoutDaysStr) : 7;
        LocalDateTime timeoutBefore = LocalDateTime.now().minusDays(timeoutDays);
        long timeoutCount = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                .eq(ExpressRecord::getStatus, "PENDING")
                .lt(ExpressRecord::getInboundTime, timeoutBefore));

        data.put("todayInbound", todayInbound);
        data.put("todayPickup", todayPickup);
        data.put("monthInbound", monthInbound);
        data.put("monthPickup", monthPickup);
        data.put("totalPending", totalPending);
        data.put("timeoutCount", timeoutCount);
        data.put("timeoutRate", totalPending > 0 ? (double) timeoutCount / totalPending : 0);

        return Result.success(data);
    }

    @GetMapping("/company-pie")
    public Result<List<Map<String, Object>>> companyPie() {
        List<ExpressRecord> allRecords = expressRecordService.list();
        Map<String, Long> companyCount = new HashMap<>();
        for (ExpressRecord r : allRecords) {
            String company = r.getExpressCompany();
            if (company != null) {
                companyCount.merge(company, 1L, Long::sum);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Long> entry : companyCount.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", entry.getKey());
            item.put("value", entry.getValue());
            result.add(item);
        }
        return Result.success(result);
    }

    @GetMapping("/employee-workload")
    public Result<List<Map<String, Object>>> employeeWorkload() {
        // 只统计真正的员工（ADMIN / STAFF），排除取件人 PICKUP_USER
        List<Employee> employees = employeeService.list(
            new LambdaQueryWrapper<Employee>()
                .in(Employee::getRole, Arrays.asList("ADMIN", "STAFF"))
                .select(Employee::getUsername, Employee::getRealName)
        );

        // 建立 username -> realName 映射，用于匹配操作记录 + 显示名称
        Map<String, String> nameMap = new HashMap<>();
        Set<String> employeeUsernames = new HashSet<>();
        for (Employee e : employees) {
            if (e.getUsername() != null && !e.getUsername().isEmpty()) {
                employeeUsernames.add(e.getUsername());
                // 显示名优先用realName，没有则用username
                String displayName = (e.getRealName() != null && !e.getRealName().isEmpty())
                    ? e.getRealName() : e.getUsername();
                nameMap.put(e.getUsername(), displayName);
            }
        }

        List<ExpressRecord> allRecords = expressRecordService.list();
        Map<String, Long> inboundCount = new HashMap<>();
        Map<String, Long> pickupCount = new HashMap<>();
        Map<String, Set<Long>> uniqueRecordIds = new HashMap<>();

        for (ExpressRecord r : allRecords) {
            String inboundOp = r.getInboundOperatorName();
            String pickupOp = r.getPickupOperatorName();

            // 用 username 匹配，用 realName 作为显示名称
            if (inboundOp != null && employeeUsernames.contains(inboundOp)) {
                inboundCount.merge(inboundOp, 1L, Long::sum);
                uniqueRecordIds.computeIfAbsent(inboundOp, k -> new HashSet<>()).add(r.getId());
            }
            if (pickupOp != null && employeeUsernames.contains(pickupOp)) {
                pickupCount.merge(pickupOp, 1L, Long::sum);
                uniqueRecordIds.computeIfAbsent(pickupOp, k -> new HashSet<>()).add(r.getId());
            }
        }

        // 确保所有员工都出现在结果中
        for (String uname : employeeUsernames) {
            if (!inboundCount.containsKey(uname) && !pickupCount.containsKey(uname)) {
                inboundCount.put(uname, 0L);
                pickupCount.put(uname, 0L);
                uniqueRecordIds.put(uname, new HashSet<>());
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (String uname : employeeUsernames) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", nameMap.getOrDefault(uname, uname)); // 显示 realName
            item.put("inboundCount", inboundCount.getOrDefault(uname, 0L));
            item.put("pickupCount", pickupCount.getOrDefault(uname, 0L));
            Set<Long> ids = uniqueRecordIds.get(uname);
            item.put("total", ids != null ? (long) ids.size() : 0L);
            result.add(item);
        }
        result.sort((a, b) -> Long.compare((Long) b.get("total"), (Long) a.get("total")));
        return Result.success(result);
    }

    @GetMapping("/operation-logs")
    public Result<List<OperationLog>> operationLogs(@RequestParam(defaultValue = "50") Integer limit,
                                                     HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        if (claims == null) {
            return Result.error(403, "无权限访问");
        }
        String role = claims.get("role", String.class);
        // 只有管理员可查看操作日志
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "无权限访问");
        }
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(OperationLog::getCreateTime)
               .last("LIMIT " + limit);
        return Result.success(operationLogService.list(wrapper));
    }

    /** 近N天入库/取件趋势数据 */
    @GetMapping("/trend")
    public Result<Map<String, Object>> trend(@RequestParam(defaultValue = "7") Integer days) {
        Map<String, Object> result = new HashMap<>();
        List<String> dates = new ArrayList<>();
        List<Long> inboundData = new ArrayList<>();
        List<Long> pickupData = new ArrayList<>();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime dayEnd = LocalDateTime.of(date, LocalTime.MAX);
            dates.add(date.format(fmt));

            long inboundCount = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                    .between(ExpressRecord::getInboundTime, dayStart, dayEnd));
            long pickupCount = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                    .between(ExpressRecord::getPickupTime, dayStart, dayEnd));

            inboundData.add(inboundCount);
            pickupData.add(pickupCount);
        }

        result.put("dates", dates);
        result.put("inbound", inboundData);
        result.put("pickup", pickupData);
        return Result.success(result);
    }

    /** 导出统计报表Excel */
    @PostMapping("/export-report")
    public void exportReport(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("统计报表", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        Workbook workbook = new XSSFWorkbook();

        // Sheet1: 每日统计
        Sheet sheet1 = workbook.createSheet("每日统计");
        Row header1 = sheet1.createRow(0);
        String[] h1 = {"日期", "入库量", "取件量"};
        for (int i = 0; i < h1.length; i++) header1.createCell(i).setCellValue(h1[i]);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime dayEnd = LocalDateTime.of(date, LocalTime.MAX);
            long inCnt = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                    .between(ExpressRecord::getInboundTime, dayStart, dayEnd));
            long outCnt = expressRecordService.count(new LambdaQueryWrapper<ExpressRecord>()
                    .between(ExpressRecord::getPickupTime, dayStart, dayEnd));
            Row row = sheet1.createRow(7 - i);
            row.createCell(0).setCellValue(date.format(fmt));
            row.createCell(1).setCellValue(inCnt);
            row.createCell(2).setCellValue(outCnt);
        }

        // Sheet2: 员工工作量
        Result<List<Map<String, Object>>> wlResult = employeeWorkload();
        Sheet sheet2 = workbook.createSheet("员工工作量");
        Row header2 = sheet2.createRow(0);
        String[] h2 = {"员工姓名", "入库量", "取件量", "合计经手数"};
        for (int i = 0; i < h2.length; i++) header2.createCell(i).setCellValue(h2[i]);
        List<Map<String, Object>> wlData = wlResult.getData();
        for (int i = 0; i < wlData.size(); i++) {
            Map<String, Object> item = wlData.get(i);
            Row row = sheet2.createRow(i + 1);
            row.createCell(0).setCellValue((String) item.get("name"));
            row.createCell(1).setCellValue(((Number) item.get("inboundCount")).longValue());
            row.createCell(2).setCellValue(((Number) item.get("pickupCount")).longValue());
            row.createCell(3).setCellValue(((Number) item.get("total")).longValue());
        }

        // Sheet3: 快递公司占比
        Result<List<Map<String, Object>>> pieResult = companyPie();
        Sheet sheet3 = workbook.createSheet("快递公司占比");
        Row header3 = sheet3.createRow(0);
        String[] h3 = {"公司名称", "快件数量"};
        for (int i = 0; i < h3.length; i++) header3.createCell(i).setCellValue(h3[i]);
        List<Map<String, Object>> pieData = pieResult.getData();
        for (int i = 0; i < pieData.size(); i++) {
            Map<String, Object> item = pieData.get(i);
            Row row = sheet3.createRow(i + 1);
            row.createCell(0).setCellValue((String) item.get("name"));
            row.createCell(1).setCellValue(((Number) item.get("value")).longValue());
        }

        OutputStream os = response.getOutputStream();
        workbook.write(os);
        workbook.close();
        os.flush();
    }
}