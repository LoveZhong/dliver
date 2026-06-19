package com.express.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.express.entity.OperationLog;

public interface OperationLogService extends IService<OperationLog> {
    void log(Long operatorId, String operatorName, String operationType, String description, Long targetId);
}