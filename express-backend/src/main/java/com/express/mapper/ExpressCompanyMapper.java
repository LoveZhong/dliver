package com.express.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.express.entity.ExpressCompany;

@Mapper
public interface ExpressCompanyMapper extends BaseMapper<ExpressCompany> {
}