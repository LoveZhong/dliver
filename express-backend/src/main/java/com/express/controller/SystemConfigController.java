package com.express.controller;

import com.express.dto.Result;
import com.express.entity.SystemConfig;
import com.express.service.SystemConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/config")
public class SystemConfigController {

    @Autowired
    private SystemConfigService systemConfigService;

    @GetMapping
    public Result<List<SystemConfig>> all() {
        return Result.success(systemConfigService.list());
    }

    @GetMapping("/{key}")
    public Result<String> getValue(@PathVariable String key) {
        return Result.success(systemConfigService.getConfigValue(key));
    }

    @PostMapping
    public Result<Void> setConfig(@RequestBody Map<String, String> config) {
        systemConfigService.setConfigValue(config.get("key"), config.get("value"), config.get("desc"));
        return Result.success();
    }
}