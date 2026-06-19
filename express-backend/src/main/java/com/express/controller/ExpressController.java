package com.express.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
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
import org.springframework.web.multipart.MultipartFile;

import com.express.dto.ExpressQueryDTO;
import com.express.dto.Result;
import com.express.entity.ExpressRecord;
import com.express.service.ExpressRecordService;

import io.jsonwebtoken.Claims;

@RestController
@RequestMapping("/api/express")
public class ExpressController {

    @Autowired
    private ExpressRecordService expressRecordService;

    @PostMapping("/inbound")
    public Result<ExpressRecord> inbound(@RequestBody ExpressRecord record, HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long operatorId = claims.get("userId", Long.class);
        String operatorName = claims.get("username", String.class);
        return Result.success(expressRecordService.inbound(record, operatorId, operatorName));
    }

    /**
     * 入库前预检查：查重 + 取件人状态校验
     * 返回信息供前端弹窗提示用户确认
     */
    @PostMapping("/inbound-check")
    public Result<Map<String, Object>> inboundCheck(@RequestBody ExpressRecord record) {
        Map<String, Object> result = new HashMap<>();
        result.put("canInbound", true);
        result.put("warnings", new ArrayList<String>());

        // 查重
        if (record.getTrackingNumber() != null && !record.getTrackingNumber().isEmpty()) {
            ExpressRecord existing = expressRecordService.getOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ExpressRecord>()
                    .eq(ExpressRecord::getTrackingNumber, record.getTrackingNumber())
                    .eq(ExpressRecord::getStatus, "PENDING")
                    .last("LIMIT 1"));
            if (existing != null) {
                result.put("canInbound", false);
                ((List<String>) result.get("warnings")).add("该单号已存在待取件，取件码：" + existing.getPickupCode());
            }
        }

        // 推荐货架
        String recommendedShelf = expressRecordService.recommendShelf();
        result.put("recommendedShelf", recommendedShelf);

        return Result.success(result);
    }

    @PostMapping("/batch-import")
    public Result<Void> batchImport(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            if (file == null || file.isEmpty()) {
                return Result.error("上传文件为空");
            }
            Claims claims = (Claims) request.getAttribute("claims");
            Long operatorId = claims.get("userId", Long.class);
            String operatorName = claims.get("username", String.class);
            List<ExpressRecord> records = parseExcel(file);
            System.out.println("[批量导入] 解析到 " + records.size() + " 条记录，文件: " + file.getOriginalFilename());
            if (records.isEmpty()) {
                return Result.error("Excel中未解析到有效数据，请检查文件格式（需包含：快递单号、快递公司、收件人、手机号列）");
            }
            expressRecordService.batchImport(records, operatorId, operatorName);
            System.out.println("[批量导入] 成功入库 " + records.size() + " 条记录");
            return Result.success();
        } catch (Exception e) {
            System.err.println("[批量导入] 失败: " + e.getMessage());
            e.printStackTrace();
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    /** 查询单条快递（不取件，仅显示） */
    @GetMapping("/lookup")
    public Result<ExpressRecord> lookup(@RequestParam String identifier) {
        ExpressRecord record = expressRecordService.getOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ExpressRecord>()
                .and(w -> w.eq(ExpressRecord::getPickupCode, identifier)
                        .or().eq(ExpressRecord::getTrackingNumber, identifier)));
        if (record == null) {
            return Result.error("未找到该快递记录");
        }
        return Result.success(record);
    }

    /** 根据单号/取件码取件（单条）- 员工/管理员使用，标记为代取 */
    @PostMapping("/pickup")
    public Result<ExpressRecord> pickup(@RequestParam String identifier, HttpServletRequest request) {
        try {
            Claims claims = (Claims) request.getAttribute("claims");
            Long operatorId = claims.get("userId", Long.class);
            String operatorName = claims.get("username", String.class);
            return Result.success(expressRecordService.pickupByIdentifier(identifier, operatorId, operatorName));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /** 取件人自取件（不标记为代取） */
    @PostMapping("/self-pickup")
    public Result<ExpressRecord> selfPickup(@RequestParam String identifier, HttpServletRequest request) {
        try {
            Claims claims = (Claims) request.getAttribute("claims");
            String role = claims.get("role", String.class);
            if (!"PICKUP_USER".equals(role)) {
                return Result.error("仅取件人可使用自取件功能");
            }
            String username = claims.get("username", String.class); // 取件人的username即手机号
            return Result.success(expressRecordService.selfPickup(identifier, username));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /** 取件人批量自取件（不标记为代取） */
    @PostMapping("/batch-self-pickup")
    public Result<List<ExpressRecord>> batchSelfPickup(@RequestBody List<Long> ids, HttpServletRequest request) {
        try {
            Claims claims = (Claims) request.getAttribute("claims");
            String role = claims.get("role", String.class);
            if (!"PICKUP_USER".equals(role)) {
                return Result.error("仅取件人可使用自取件功能");
            }
            return Result.success(expressRecordService.batchSelfPickup(ids));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /** 根据手机号查询待取件列表 */
    @GetMapping("/pending-by-phone")
    public Result<List<ExpressRecord>> pendingByPhone(@RequestParam String phone) {
        return Result.success(expressRecordService.queryPendingByPhone(phone));
    }

    /** 批量取件 */
    @PostMapping("/batch-pickup")
    public Result<List<ExpressRecord>> batchPickup(@RequestBody List<Long> ids, HttpServletRequest request) {
        try {
            Claims claims = (Claims) request.getAttribute("claims");
            Long operatorId = claims.get("userId", Long.class);
            String operatorName = claims.get("username", String.class);
            return Result.success(expressRecordService.batchPickup(ids, operatorId, operatorName));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/abnormal/{id}")
    public Result<ExpressRecord> markAbnormal(@PathVariable Long id, @RequestParam String reason,
                                               HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long operatorId = claims.get("userId", Long.class);
        String operatorName = claims.get("username", String.class);
        return Result.success(expressRecordService.markAbnormal(id, reason, operatorId, operatorName));
    }

    @PostMapping("/return/{id}")
    public Result<ExpressRecord> returnExpress(@PathVariable Long id, @RequestParam String reason,
                                                HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long operatorId = claims.get("userId", Long.class);
        String operatorName = claims.get("username", String.class);
        ExpressRecord record = expressRecordService.getById(id);
        if (record == null) {
            return Result.error("快递记录不存在");
        }
        record.setStatus("RETURN");
        record.setAbnormalReason(reason);
        expressRecordService.updateById(record);
        return Result.success(record);
    }

    /** 取件人查看自己的待取件（根据手机号） */
    @GetMapping("/my-pending")
    public Result<List<ExpressRecord>> myPending(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        String role = claims.get("role", String.class);
        if ("PICKUP_USER".equals(role)) {
            // 取件人：用username（即手机号）查
            String username = claims.get("username", String.class);
            return Result.success(expressRecordService.queryPendingByPhone(username));
        }
        return Result.error("无权限");
    }

    /** 取件人查看自己的已取件历史 */
    @GetMapping("/my-history")
    public Result<List<ExpressRecord>> myHistory(HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        String role = claims.get("role", String.class);
        if ("PICKUP_USER".equals(role)) {
            String username = claims.get("username", String.class);
            List<ExpressRecord> records = expressRecordService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ExpressRecord>()
                    .eq(ExpressRecord::getReceiverPhone, username)
                    .eq(ExpressRecord::getStatus, "PICKED")
                    .orderByDesc(ExpressRecord::getPickupTime));
            return Result.success(records);
        }
        return Result.error("无权限");
    }

    @PostMapping("/query")
    public Result<Map<String, Object>> query(@RequestBody ExpressQueryDTO query) {
        return Result.success(expressRecordService.queryPage(query));
    }

    @GetMapping("/{id}")
    public Result<ExpressRecord> getById(@PathVariable Long id) {
        return Result.success(expressRecordService.getById(id));
    }

    /** 编辑快递信息（仅允许编辑待取件状态的记录） */
    @PutMapping("/{id}")
    public Result<ExpressRecord> updateExpress(@PathVariable Long id, @RequestBody ExpressRecord record,
                                                HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long operatorId = claims.get("userId", Long.class);
        String operatorName = claims.get("username", String.class);
        return Result.success(expressRecordService.updateExpress(id, record, operatorId, operatorName));
    }

    /** 作废/删除入库记录（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> deleteExpress(@PathVariable Long id, HttpServletRequest request) {
        Claims claims = (Claims) request.getAttribute("claims");
        Long operatorId = claims.get("userId", Long.class);
        String operatorName = claims.get("username", String.class);
        expressRecordService.deleteExpress(id, operatorId, operatorName);
        return Result.success();
    }

    /** 查询指定快递的操作记录时间线 */
    @GetMapping("/{id}/logs")
    public Result<List<Map<String, Object>>> getExpressLogs(@PathVariable Long id) {
        return Result.success(expressRecordService.getExpressLogs(id));
    }

    @PostMapping("/export")
    public void export(@RequestBody ExpressQueryDTO query, HttpServletResponse response) throws IOException {
        List<ExpressRecord> records = expressRecordService.queryAll(query);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("快递记录导出", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("快递记录");
        Row header = sheet.createRow(0);
        String[] headers = {"快递单号", "快递公司", "收件人", "手机号", "取件码", "货架", "状态", "入库时间", "取件时间", "入库操作人", "取件操作人"};
        for (int i = 0; i < headers.length; i++) {
            header.createCell(i).setCellValue(headers[i]);
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < records.size(); i++) {
            ExpressRecord r = records.get(i);
            Row row = sheet.createRow(i + 1);
            row.createCell(0).setCellValue(r.getTrackingNumber() != null ? r.getTrackingNumber() : "");
            row.createCell(1).setCellValue(r.getExpressCompany() != null ? r.getExpressCompany() : "");
            row.createCell(2).setCellValue(r.getReceiverName() != null ? r.getReceiverName() : "");
            row.createCell(3).setCellValue(r.getReceiverPhone() != null ? r.getReceiverPhone() : "");
            row.createCell(4).setCellValue(r.getPickupCode() != null ? r.getPickupCode() : "");
            row.createCell(5).setCellValue(r.getShelfCode() != null ? r.getShelfCode() : "");
            String status;
            switch (r.getStatus()) {
                case "PENDING": status = "待取"; break;
                case "PICKED": status = "已取"; break;
                case "ABNORMAL": status = "异常"; break;
                case "RETURN": status = "退回"; break;
                default: status = r.getStatus();
            }
            row.createCell(6).setCellValue(status);
            row.createCell(7).setCellValue(r.getInboundTime() != null ? r.getInboundTime().format(fmt) : "");
            row.createCell(8).setCellValue(r.getPickupTime() != null ? r.getPickupTime().format(fmt) : "");
            row.createCell(9).setCellValue(r.getInboundOperatorName() != null ? r.getInboundOperatorName() : "");
            row.createCell(10).setCellValue(r.getPickupOperatorName() != null ? r.getPickupOperatorName() : "");
        }
        OutputStream os = response.getOutputStream();
        workbook.write(os);
        workbook.close();
        os.flush();
    }

    private List<ExpressRecord> parseExcel(MultipartFile file) throws IOException {
        List<ExpressRecord> records = new ArrayList<>();
        Workbook workbook = new XSSFWorkbook(file.getInputStream());
        Sheet sheet = workbook.getSheetAt(0);
        System.out.println("[批量导入] Sheet: " + sheet.getSheetName() + ", 总行数: " + (sheet.getLastRowNum() + 1));

        int skipped = 0;
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) { skipped++; continue; }

            try {
                ExpressRecord record = new ExpressRecord();
                record.setTrackingNumber(getCellString(row.getCell(0)));
                record.setExpressCompany(getCellString(row.getCell(1)));
                record.setReceiverName(getCellString(row.getCell(2)));
                record.setReceiverPhone(getCellString(row.getCell(3)));
                record.setShelfCode(getCellString(row.getCell(4)));

                if (record.getTrackingNumber() == null || record.getTrackingNumber().isEmpty()) {
                    skipped++;
                    continue;
                }
                System.out.println("[批量导入] Row " + i + ": " + record.getTrackingNumber()
                    + " | " + record.getExpressCompany() + " | " + record.getReceiverName()
                    + " | " + record.getReceiverPhone() + " | " + record.getShelfCode());
                records.add(record);
            } catch (Exception e) {
                System.err.println("[批量导入] Row " + i + " 解析异常: " + e.getMessage());
                skipped++;
            }
        }
        System.out.println("[批量导入] 解析完成: 有效=" + records.size() + ", 跳过=" + skipped);
        workbook.close();
        return records;
    }

    private String getCellString(Cell cell) {
        if (cell == null) return null;
        try {
            switch (cell.getCellType()) {
                case STRING:
                    return cell.getStringCellValue().trim();
                case NUMERIC:
                    // 防止科学计数法：手机号/单号等长数字用字符串输出
                    double numVal = cell.getNumericCellValue();
                    if (numVal == Math.floor(numVal) && !Double.isInfinite(numVal)) {
                        // 整数值，转为字符串避免 1.511746E10 这种格式
                        long longVal = (long) numVal;
                        return String.valueOf(longVal);
                    }
                    return String.valueOf(numVal);
                case BOOLEAN:
                    return String.valueOf(cell.getBooleanCellValue());
                case FORMULA:
                    try {
                        return cell.getStringCellValue().trim();
                    } catch (Exception e) {
                        return String.valueOf(cell.getNumericCellValue());
                    }
                default:
                    cell.setCellType(CellType.STRING);
                    return cell.getStringCellValue().trim();
            }
        } catch (Exception e) {
            System.err.println("[批量导入] 单元格读取失败: " + e.getMessage());
            return null;
        }
    }
}