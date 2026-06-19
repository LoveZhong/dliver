package com.express.service.impl;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.express.entity.ExpressCompany;
import com.express.mapper.ExpressCompanyMapper;
import com.express.service.ExpressCompanyService;

@Service
public class ExpressCompanyServiceImpl extends ServiceImpl<ExpressCompanyMapper, ExpressCompany> implements ExpressCompanyService {
}