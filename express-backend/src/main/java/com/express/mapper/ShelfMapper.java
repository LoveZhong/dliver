package com.express.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.express.entity.Shelf;

@Mapper
public interface ShelfMapper extends BaseMapper<Shelf> {
}