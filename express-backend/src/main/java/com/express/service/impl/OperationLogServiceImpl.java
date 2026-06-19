package com.express.service.impl;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.express.entity.OperationLog;
import com.express.mapper.OperationLogMapper;
import com.express.service.OperationLogService;

@Service
public class OperationLogServiceImpl extends ServiceImpl<OperationLogMapper, OperationLog> implements OperationLogService {

    @Override
    public void log(Long operatorId, String operatorName, String operationType, String description, Long targetId) {
        OperationLog log = new OperationLog();
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setOperationType(operationType);
        log.setDescription(description);
        log.setTargetId(targetId);
        save(log);
    }
}