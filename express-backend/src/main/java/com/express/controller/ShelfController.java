package com.express.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.express.dto.Result;
import com.express.entity.Shelf;
import com.express.service.ShelfService;

@RestController
@RequestMapping("/api/shelf")
public class ShelfController {

    @Autowired
    private ShelfService shelfService;

    @GetMapping("/list")
    public Result<List<Shelf>> list() {
        return Result.success(shelfService.list(
                new LambdaQueryWrapper<Shelf>().eq(Shelf::getStatus, 1)));
    }

    @GetMapping
    public Result<List<Shelf>> all() {
        return Result.success(shelfService.list());
    }

    @PostMapping
    public Result<Void> create(@RequestBody Shelf shelf) {
        String code = shelf.getShelfCode();
        if (code == null || code.trim().isEmpty()) {
            return Result.error("货架编号不能为空");
        }
        // 校验货架编号格式：不能是纯数字（防止ID被误存为编号）
        if (code.trim().matches("^\\d+$")) {
            return Result.error("货架编号不能是纯数字，请使用如 A-01、B-02 格式");
        }
        // 检查是否重复
        long count = shelfService.count(new LambdaQueryWrapper<Shelf>().eq(Shelf::getShelfCode, code.trim()));
        if (count > 0) {
            return Result.error("该货架编号已存在");
        }
        shelf.setShelfCode(code.trim());
        shelf.setStatus(1);
        shelfService.save(shelf);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Shelf shelf) {
        String code = shelf.getShelfCode();
        if (code == null || code.trim().isEmpty()) {
            return Result.error("货架编号不能为空");
        }
        if (code.trim().matches("^\\d+$")) {
            return Result.error("货架编号不能是纯数字，请使用如 A-01、B-02 格式");
        }
        shelf.setShelfCode(code.trim());
        shelfService.updateById(shelf);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        shelfService.removeById(id);
        return Result.success();
    }
}