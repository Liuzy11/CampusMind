package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.NoticeService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(noticeService.list());
    }

    @PostMapping
    @RequireRole({"admin"})
    public ApiResponse<Void> create(@RequestBody Map<String, Object> body) {
        noticeService.create(body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> delete(@PathVariable int id) {
        noticeService.delete(id);
        return ApiResponse.ok();
    }
}
