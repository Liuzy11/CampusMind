package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.Param;
import com.campusmind.common.RequireRole;
import com.campusmind.service.ActivityService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(required = false) Integer status,
                                                       @RequestParam(required = false) String category,
                                                       @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(activityService.list(status, category, keyword));
    }

    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.ok(activityService.mine());
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable int id) {
        return ApiResponse.ok(activityService.detail(id));
    }

    @PostMapping("/{id}/signup")
    public ApiResponse<Map<String, Object>> signup(@PathVariable int id) {
        return ApiResponse.ok(activityService.signup(id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<Void> cancel(@PathVariable int id) {
        activityService.cancel(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/checkin")
    public ApiResponse<Void> checkin(@PathVariable int id, @RequestBody Map<String, Object> body) {
        activityService.checkin(id, Param.str(body, "code"));
        return ApiResponse.ok();
    }

    @PostMapping
    @RequireRole({"teacher", "cadre", "admin"})
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(activityService.create(body));
    }

    @GetMapping("/{id}/signups")
    public ApiResponse<List<Map<String, Object>>> signups(@PathVariable int id) {
        return ApiResponse.ok(activityService.signups(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(activityService.update(id, body));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable int id) {
        activityService.delete(id);
        return ApiResponse.ok();
    }
}
