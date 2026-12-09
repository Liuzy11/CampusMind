package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.CanteenService;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/canteens")
public class CanteenController {

    private final CanteenService canteenService;

    public CanteenController(CanteenService canteenService) {
        this.canteenService = canteenService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(canteenService.list());
    }

    @GetMapping("/crowding/today")
    public ApiResponse<List<Map<String, Object>>> crowdingToday() {
        return ApiResponse.ok(canteenService.crowdingToday());
    }

    @GetMapping("/{id}/dishes")
    public ApiResponse<List<Map<String, Object>>> dishes(@PathVariable int id) {
        return ApiResponse.ok(canteenService.dishes(id));
    }

    @PostMapping
    @RequireRole({"admin"})
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        int id = canteenService.createCanteen(body);
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", id);
        return ApiResponse.ok(m);
    }

    @PutMapping("/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        canteenService.updateCanteen(id, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> delete(@PathVariable int id) {
        canteenService.deleteCanteen(id);
        return ApiResponse.ok();
    }

    @PostMapping("/windows")
    @RequireRole({"admin"})
    public ApiResponse<Map<String, Object>> createWindow(@RequestBody Map<String, Object> body) {
        int id = canteenService.createWindow(body);
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", id);
        return ApiResponse.ok(m);
    }

    @PutMapping("/windows/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> updateWindow(@PathVariable int id, @RequestBody Map<String, Object> body) {
        canteenService.updateWindow(id, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/windows/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> deleteWindow(@PathVariable int id) {
        canteenService.deleteWindow(id);
        return ApiResponse.ok();
    }
}
