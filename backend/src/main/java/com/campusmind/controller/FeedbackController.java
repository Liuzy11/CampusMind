package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.FeedbackService;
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
@RequestMapping("/api/feedbacks")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    public ApiResponse<Void> create(@RequestBody Map<String, Object> body) {
        feedbackService.create(body);
        return ApiResponse.ok();
    }

    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.ok(feedbackService.mine());
    }

    @GetMapping
    @RequireRole({"admin"})
    public ApiResponse<List<Map<String, Object>>> all() {
        return ApiResponse.ok(feedbackService.all());
    }

    @PutMapping("/{id}/reply")
    @RequireRole({"admin"})
    public ApiResponse<Void> reply(@PathVariable int id, @RequestBody Map<String, Object> body) {
        feedbackService.reply(id, body);
        return ApiResponse.ok();
    }
}
