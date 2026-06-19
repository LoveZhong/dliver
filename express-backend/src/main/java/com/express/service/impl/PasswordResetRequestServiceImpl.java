package com.express.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.express.entity.PasswordResetRequest;
import com.express.mapper.PasswordResetRequestMapper;
import com.express.service.PasswordResetRequestService;
import org.springframework.stereotype.Service;

@Service
public class PasswordResetRequestServiceImpl extends ServiceImpl<PasswordResetRequestMapper, PasswordResetRequest> implements PasswordResetRequestService {
}
