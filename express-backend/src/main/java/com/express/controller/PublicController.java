package com.express.controller;

import com.express.dto.Result;
import com.express.utils.BcryptUtil;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("timestamp", System.currentTimeMillis());
        return Result.success(result);
    }

    @GetMapping("/encode")
    public Result<String> encode(@RequestParam String password) {
        return Result.success(BcryptUtil.encode(password));
    }
}