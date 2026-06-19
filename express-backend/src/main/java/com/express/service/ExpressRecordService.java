package com.express.service;

import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.extension.service.IService;
import com.express.dto.ExpressQueryDTO;
import com.express.entity.ExpressRecord;

public interface ExpressRecordService extends IService<ExpressRecord> {
    ExpressRecord inbound(ExpressRecord record, Long operatorId, String operatorName);
    /** 根据单号/取件码取件（单条） */
    ExpressRecord pickupByIdentifier(String identifier, Long operatorId, String operatorName);
    /** 根据手机号查询待取件列表 */
    List<ExpressRecord> queryPendingByPhone(String phone);
    /** 批量取件（根据ID列表） */
    List<ExpressRecord> batchPickup(List<Long> ids, Long operatorId, String operatorName);
    /** 取件人自取件（不标记代取） */
    ExpressRecord selfPickup(String identifier, String recipientPhone);
    /** 取件人批量自取件（不标记代取） */
    List<ExpressRecord> batchSelfPickup(List<Long> ids);
    ExpressRecord markAbnormal(Long id, String reason, Long operatorId, String operatorName);
    Map<String, Object> queryPage(ExpressQueryDTO query);
    List<ExpressRecord> queryAll(ExpressQueryDTO query);
    void batchImport(List<ExpressRecord> records, Long operatorId, String operatorName);
    /** 智能货架推荐：返回待取件最少的货架编号 */
    String recommendShelf();
    /** 编辑快递信息（仅PENDING状态可编辑） */
    ExpressRecord updateExpress(Long id, ExpressRecord record, Long operatorId, String operatorName);
    /** 作废删除快递记录（逻辑删除） */
    void deleteExpress(Long id, Long operatorId, String operatorName);
    /** 查询指定快递的操作记录时间线 */
    List<Map<String, Object>> getExpressLogs(Long expressId);
}