package com.express.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.express.entity.Recipient;
import org.apache.ibatis.annotations.Mapper;

/**
 * 取件人 Mapper
 */
@Mapper
public interface RecipientMapper extends BaseMapper<Recipient> {
}