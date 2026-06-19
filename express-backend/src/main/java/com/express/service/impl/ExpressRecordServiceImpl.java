package com.express.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.express.dto.ExpressQueryDTO;
import com.express.entity.ExpressRecord;
import com.express.entity.OperationLog;
import com.express.entity.Recipient;
import com.express.entity.Shelf;
import com.express.mapper.ExpressRecordMapper;
import com.express.mapper.RecipientMapper;
import com.express.mapper.ShelfMapper;
import com.express.service.ExpressRecordService;
import com.express.service.OperationLogService;
import com.express.utils.PickupCodeUtil;

@Service
public class ExpressRecordServiceImpl extends ServiceImpl<ExpressRecordMapper, ExpressRecord> implements ExpressRecordService {

    @Autowired
    private OperationLogService operationLogService;

    @Autowired
    private RecipientMapper recipientMapper;

    @Autowired
    private ShelfMapper shelfMapper;

    @Override
    public ExpressRecord inbound(ExpressRecord record, Long operatorId, String operatorName) {
        // 1. 入库查重：检查同单号是否已存在待取件
        if (StringUtils.hasText(record.getTrackingNumber())) {
            ExpressRecord existing = getOne(new LambdaQueryWrapper<ExpressRecord>()
                    .eq(ExpressRecord::getTrackingNumber, record.getTrackingNumber())
                    .eq(ExpressRecord::getStatus, "PENDING")
                    .last("LIMIT 1"));
            if (existing != null) {
                throw new RuntimeException("DUPLICATE:该快递单号" + record.getTrackingNumber() + "已存在待取件记录，取件码为" + existing.getPickupCode());
            }
        }

        // 2. 校验收件人手机号对应的取件人状态（禁用后不能入库）
        if (StringUtils.hasText(record.getReceiverPhone())) {
            Recipient recipient = recipientMapper.selectOne(
                    new LambdaQueryWrapper<Recipient>()
                            .eq(Recipient::getPhone, record.getReceiverPhone()));
            if (recipient != null && recipient.getStatus() != null && recipient.getStatus() == 0) {
                throw new RuntimeException("DISABLED:该手机号" + record.getReceiverPhone() + "对应的取件人账号已被禁用，无法入库");
            }
            // 自动关联正常状态的取件人
            if (recipient != null && (recipient.getStatus() == null || recipient.getStatus() == 1)) {
                record.setRecipientId(recipient.getId());
            }
        }

        // 3. 智能货架推荐：未指定货架时自动分配使用最少的货架
        if (!StringUtils.hasText(record.getShelfCode())) {
            String recommendedShelf = recommendShelf();
            if (recommendedShelf != null) {
                record.setShelfCode(recommendedShelf);
            }
        }

        record.setPickupCode(PickupCodeUtil.generate());
        record.setStatus("PENDING");
        record.setInboundTime(LocalDateTime.now());
        record.setInboundOperatorId(operatorId);
        record.setInboundOperatorName(operatorName);
        save(record);
        operationLogService.log(operatorId, operatorName, "快递入库",
                "快递" + record.getTrackingNumber() + "入库,取件码:" + record.getPickupCode() + ",货架:" + record.getShelfCode(), record.getId());
        return record;
    }

    @Override
    public ExpressRecord pickupByIdentifier(String identifier, Long operatorId, String operatorName) {
        ExpressRecord record = getOne(new LambdaQueryWrapper<ExpressRecord>()
                .and(w -> w.eq(ExpressRecord::getPickupCode, identifier)
                        .or().eq(ExpressRecord::getTrackingNumber, identifier)));
        if (record == null) {
            throw new RuntimeException("未找到该快递记录，请核对单号或取件码");
        }
        if (!"PENDING".equals(record.getStatus()) && !"ABNORMAL".equals(record.getStatus())) {
            throw new RuntimeException("该快递状态为" + record.getStatus() + "，无法取件");
        }
        // 员工/管理员操作取件均为代取
        record.setStatus("PICKED");
        record.setPickupTime(LocalDateTime.now());
        record.setPickupOperatorId(operatorId);
        record.setPickupOperatorName(operatorName);
        record.setProxyEmployeeId(operatorId);
        record.setProxyEmployeeName(operatorName);
        record.setProxyTime(LocalDateTime.now());
        updateById(record);
        operationLogService.log(operatorId, operatorName, "快递取件",
                "快递" + record.getTrackingNumber() + "已取件(代取)", record.getId());
        return record;
    }

    @Override
    public List<ExpressRecord> queryPendingByPhone(String phone) {
        return list(new LambdaQueryWrapper<ExpressRecord>()
                .eq(ExpressRecord::getReceiverPhone, phone)
                .eq(ExpressRecord::getStatus, "PENDING")
                .orderByDesc(ExpressRecord::getCreateTime));
    }

    @Override
    public List<ExpressRecord> batchPickup(List<Long> ids, Long operatorId, String operatorName) {
        List<ExpressRecord> records = new ArrayList<>();
        for (Long id : ids) {
            ExpressRecord record = getById(id);
            if (record == null) {
                throw new RuntimeException("快递记录不存在: " + id);
            }
            if (!"PENDING".equals(record.getStatus()) && !"ABNORMAL".equals(record.getStatus())) {
                throw new RuntimeException("快递" + record.getTrackingNumber() + "状态为" + record.getStatus() + "，无法取件");
            }
            record.setStatus("PICKED");
            record.setPickupTime(LocalDateTime.now());
            record.setPickupOperatorId(operatorId);
            record.setPickupOperatorName(operatorName);
            record.setProxyEmployeeId(operatorId);
            record.setProxyEmployeeName(operatorName);
            record.setProxyTime(LocalDateTime.now());
            updateById(record);
            records.add(record);
        }
        operationLogService.log(operatorId, operatorName, "批量取件",
                "批量取件" + ids.size() + "条快递", null);
        return records;
    }

    @Override
    public ExpressRecord selfPickup(String identifier, String recipientPhone) {
        ExpressRecord record = getOne(new LambdaQueryWrapper<ExpressRecord>()
                .and(w -> w.eq(ExpressRecord::getPickupCode, identifier)
                        .or().eq(ExpressRecord::getTrackingNumber, identifier)));
        if (record == null) {
            throw new RuntimeException("未找到该快递记录，请核对单号或取件码");
        }
        if (!"PENDING".equals(record.getStatus()) && !"ABNORMAL".equals(record.getStatus())) {
            throw new RuntimeException("该快递状态为" + record.getStatus() + "，无法取件");
        }
        // 验证是否是自己的快递（通过手机号匹配）
        if (!recipientPhone.equals(record.getReceiverPhone())) {
            throw new RuntimeException("只能取件自己的快递，如需帮人代取请使用代取功能");
        }
        // 自取件：不标记代取信息
        record.setStatus("PICKED");
        record.setPickupTime(LocalDateTime.now());
        updateById(record);
        operationLogService.log(null, recipientPhone, "自取件",
                "快递" + record.getTrackingNumber() + "已自取", record.getId());
        return record;
    }

    @Override
    public List<ExpressRecord> batchSelfPickup(List<Long> ids) {
        List<ExpressRecord> records = new ArrayList<>();
        for (Long id : ids) {
            ExpressRecord record = getById(id);
            if (record == null) {
                throw new RuntimeException("快递记录不存在: " + id);
            }
            if (!"PENDING".equals(record.getStatus()) && !"ABNORMAL".equals(record.getStatus())) {
                throw new RuntimeException("快递" + record.getTrackingNumber() + "状态为" + record.getStatus() + "，无法取件");
            }
            // 自取件：不标记代取信息
            record.setStatus("PICKED");
            record.setPickupTime(LocalDateTime.now());
            updateById(record);
            records.add(record);
        }
        operationLogService.log(null, "取件人", "批量自取件",
                "批量自取件" + ids.size() + "条快递", null);
        return records;
    }

    @Override
    public ExpressRecord markAbnormal(Long id, String reason, Long operatorId, String operatorName) {
        ExpressRecord record = getById(id);
        if (record == null) {
            throw new RuntimeException("快递记录不存在");
        }
        record.setStatus("ABNORMAL");
        record.setAbnormalReason(reason);
        updateById(record);
        operationLogService.log(operatorId, operatorName, "异常处理",
                "快递" + record.getTrackingNumber() + "标记异常:" + reason, record.getId());
        return record;
    }

    @Override
    public Map<String, Object> queryPage(ExpressQueryDTO query) {
        LambdaQueryWrapper<ExpressRecord> wrapper = buildQueryWrapper(query);
        wrapper.orderByDesc(ExpressRecord::getCreateTime);
        Page<ExpressRecord> page = page(new Page<>(query.getPage(), query.getPageSize()), wrapper);
        Map<String, Object> result = new HashMap<>();
        result.put("total", page.getTotal());
        result.put("records", page.getRecords());
        return result;
    }

    @Override
    public List<ExpressRecord> queryAll(ExpressQueryDTO query) {
        LambdaQueryWrapper<ExpressRecord> wrapper = buildQueryWrapper(query);
        wrapper.orderByDesc(ExpressRecord::getCreateTime);
        return list(wrapper);
    }

    @Override
    public void batchImport(List<ExpressRecord> records, Long operatorId, String operatorName) {
        for (ExpressRecord record : records) {
            // 批量导入也检查禁用取件人
            if (StringUtils.hasText(record.getReceiverPhone())) {
                Recipient recipient = recipientMapper.selectOne(
                        new LambdaQueryWrapper<Recipient>()
                                .eq(Recipient::getPhone, record.getReceiverPhone()));
                if (recipient != null && recipient.getStatus() != null && recipient.getStatus() == 0) {
                    throw new RuntimeException("DISABLED:该手机号" + record.getReceiverPhone() + "对应的取件人账号已被禁用，无法入库");
                }
                if (recipient != null && (recipient.getStatus() == null || recipient.getStatus() == 1)) {
                    record.setRecipientId(recipient.getId());
                }
            }
            // 智能货架推荐
            if (!StringUtils.hasText(record.getShelfCode())) {
                String recommendedShelf = recommendShelf();
                if (recommendedShelf != null) {
                    record.setShelfCode(recommendedShelf);
                }
            }
            record.setPickupCode(PickupCodeUtil.generate());
            record.setStatus("PENDING");
            record.setInboundTime(LocalDateTime.now());
            record.setInboundOperatorId(operatorId);
            record.setInboundOperatorName(operatorName);
        }
        saveBatch(records);
        operationLogService.log(operatorId, operatorName, "批量入库",
                "批量导入" + records.size() + "条快递记录", null);
    }

    /**
     * 智能货架推荐：返回当前待取件数量最少的可用货架
     */
    public String recommendShelf() {
        // 获取所有启用的货架
        List<Shelf> shelfList = shelfMapper.selectList(
                new LambdaQueryWrapper<Shelf>().eq(Shelf::getStatus, 1));
        if (shelfList == null || shelfList.isEmpty()) {
            return null;
        }
        // 找到待取件最少的货架
        String bestShelf = null;
        int minCount = Integer.MAX_VALUE;
        for (Shelf shelf : shelfList) {
            Long count = count(new LambdaQueryWrapper<ExpressRecord>()
                    .eq(ExpressRecord::getShelfCode, shelf.getShelfCode())
                    .eq(ExpressRecord::getStatus, "PENDING"));
            if (count < minCount) {
                minCount = count.intValue();
                bestShelf = shelf.getShelfCode();
            }
        }
        return bestShelf;
    }

    private LambdaQueryWrapper<ExpressRecord> buildQueryWrapper(ExpressQueryDTO query) {
        LambdaQueryWrapper<ExpressRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq(ExpressRecord::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getTrackingNumber())) {
            wrapper.like(ExpressRecord::getTrackingNumber, query.getTrackingNumber());
        }
        if (StringUtils.hasText(query.getReceiverPhone())) {
            wrapper.eq(ExpressRecord::getReceiverPhone, query.getReceiverPhone());
        }
        if (StringUtils.hasText(query.getExpressCompany())) {
            wrapper.eq(ExpressRecord::getExpressCompany, query.getExpressCompany());
        }
        if (StringUtils.hasText(query.getShelfCode())) {
            wrapper.eq(ExpressRecord::getShelfCode, query.getShelfCode());
        }
        if (StringUtils.hasText(query.getStartDate())) {
            wrapper.ge(ExpressRecord::getCreateTime, query.getStartDate());
        }
        if (StringUtils.hasText(query.getEndDate())) {
            wrapper.le(ExpressRecord::getCreateTime, query.getEndDate() + " 23:59:59");
        }
        return wrapper;
    }

    @Override
    public ExpressRecord updateExpress(Long id, ExpressRecord record, Long operatorId, String operatorName) {
        ExpressRecord existing = getById(id);
        if (existing == null) {
            throw new RuntimeException("快递记录不存在");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            throw new RuntimeException("只有待取件状态的快递才能编辑，当前状态：" + existing.getStatus());
        }
        // 仅允许编辑以下字段
        if (StringUtils.hasText(record.getReceiverName())) {
            existing.setReceiverName(record.getReceiverName().trim());
        }
        if (StringUtils.hasText(record.getReceiverPhone())) {
            existing.setReceiverPhone(record.getReceiverPhone().trim());
        }
        if (StringUtils.hasText(record.getExpressCompany())) {
            existing.setExpressCompany(record.getExpressCompany().trim());
        }
        if (StringUtils.hasText(record.getShelfCode())) {
            existing.setShelfCode(record.getShelfCode().trim());
        }
        updateById(existing);
        operationLogService.log(operatorId, operatorName, "编辑快递",
                "编辑快递" + existing.getTrackingNumber() + "信息", id);
        return existing;
    }

    @Override
    public void deleteExpress(Long id, Long operatorId, String operatorName) {
        ExpressRecord existing = getById(id);
        if (existing == null) {
            throw new RuntimeException("快递记录不存在");
        }
        if ("PICKED".equals(existing.getStatus()) || "RETURN".equals(existing.getStatus())) {
            throw new RuntimeException("已取件或已退回的快递不能作废删除");
        }
        removeById(id); // 逻辑删除（@TableLogic）
        operationLogService.log(operatorId, operatorName, "作废快递",
                "作废快递" + existing.getTrackingNumber() + "（原状态:" + existing.getStatus() + "）", id);
    }

    @Override
    public List<Map<String, Object>> getExpressLogs(Long expressId) {
        List<OperationLog> logs = operationLogService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getTargetId, expressId)
                        .orderByAsc(OperationLog::getCreateTime));
        List<Map<String, Object>> result = new ArrayList<>();
        for (OperationLog log : logs) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", log.getId());
            item.put("operationType", log.getOperationType());
            item.put("description", log.getDescription());
            item.put("operatorName", log.getOperatorName());
            item.put("createTime", log.getCreateTime());
            result.add(item);
        }
        return result;
    }
}