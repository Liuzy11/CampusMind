package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.RepairService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/repairs")
public class RepairController {

    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(repairService.create(body));
    }

    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.ok(repairService.mine());
    }

    @GetMapping
    @RequireRole({"admin", "teacher"})
    public ApiResponse<List<Map<String, Object>>> all() {
        return ApiResponse.ok(repairService.all());
    }

    @PutMapping("/{id}/status")
    @RequireRole({"admin", "teacher"})
    public ApiResponse<Map<String, Object>> updateStatus(@PathVariable int id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(repairService.updateStatus(id, body));
    }
}
