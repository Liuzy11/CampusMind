package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.CourseService;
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
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.ok(courseService.mine());
    }

    /** 共享课表: 查询他人班级课表与同班同学列表 */
    @GetMapping("/class")
    public ApiResponse<Map<String, Object>> byClass(@RequestParam(required = false) String className) {
        return ApiResponse.ok(courseService.byClass(className));
    }

    @GetMapping
    @RequireRole({"admin"})
    public ApiResponse<List<Map<String, Object>>> all() {
        return ApiResponse.ok(courseService.all());
    }

    @PostMapping
    @RequireRole({"admin"})
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(courseService.create(body));
    }

    @PutMapping("/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Map<String, Object>> update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(courseService.update(id, body));
    }

    @DeleteMapping("/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> delete(@PathVariable int id) {
        courseService.delete(id);
        return ApiResponse.ok();
    }
}
