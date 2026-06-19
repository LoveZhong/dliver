package com.express.service.impl;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.express.entity.Shelf;
import com.express.mapper.ShelfMapper;
import com.express.service.ShelfService;

@Service
public class ShelfServiceImpl extends ServiceImpl<ShelfMapper, Shelf> implements ShelfService {
}