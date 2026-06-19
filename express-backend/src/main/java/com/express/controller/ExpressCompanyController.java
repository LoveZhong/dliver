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
import com.express.entity.ExpressCompany;
import com.express.service.ExpressCompanyService;

@RestController
@RequestMapping("/api/company")
public class ExpressCompanyController {

    @Autowired
    private ExpressCompanyService expressCompanyService;

    @GetMapping("/list")
    public Result<List<ExpressCompany>> list() {
        return Result.success(expressCompanyService.list(
                new LambdaQueryWrapper<ExpressCompany>().eq(ExpressCompany::getStatus, 1)));
    }

    @GetMapping
    public Result<List<ExpressCompany>> all() {
        return Result.success(expressCompanyService.list());
    }

    @PostMapping
    public Result<Void> create(@RequestBody ExpressCompany company) {
        expressCompanyService.save(company);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody ExpressCompany company) {
        expressCompanyService.updateById(company);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        expressCompanyService.removeById(id);
        return Result.success();
    }
}