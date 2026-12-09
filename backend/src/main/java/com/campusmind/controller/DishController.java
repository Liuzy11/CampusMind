package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.DishService;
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
@RequestMapping("/api/dishes")
public class DishController {

    private final DishService dishService;

    public DishController(DishService dishService) {
        this.dishService = dishService;
    }

    @PostMapping("/{id}/like")
    public ApiResponse<Map<String, Object>> like(@PathVariable int id) {
        return ApiResponse.ok(dishService.toggleLike(id));
    }

    @GetMapping("/recommend")
    public ApiResponse<List<Map<String, Object>>> recommend() {
        return ApiResponse.ok(dishService.recommend());
    }

    @PostMapping
    @RequireRole({"admin"})
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        int id = dishService.createDish(body);
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", id);
        return ApiResponse.ok(m);
    }

    @PutMapping("/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        dishService.updateDish(id, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> delete(@PathVariable int id) {
        dishService.deleteDish(id);
        return ApiResponse.ok();
    }
}
