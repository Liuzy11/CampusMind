package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.StudyService;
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
@RequestMapping("/api/study")
public class StudyController {

    private final StudyService studyService;

    public StudyController(StudyService studyService) {
        this.studyService = studyService;
    }

    @GetMapping("/buildings")
    public ApiResponse<List<Map<String, Object>>> buildings() {
        return ApiResponse.ok(studyService.buildings());
    }

    @GetMapping("/classrooms")
    public ApiResponse<List<Map<String, Object>>> classrooms(@RequestParam(required = false) String date,
                                                             @RequestParam(required = false) Integer timeSlot) {
        return ApiResponse.ok(studyService.classrooms(date, timeSlot));
    }

    @GetMapping("/classrooms/{id}/seats")
    public ApiResponse<Map<String, Object>> seats(@PathVariable int id,
                                                  @RequestParam(required = false) String date,
                                                  @RequestParam(required = false) Integer timeSlot) {
        return ApiResponse.ok(studyService.seats(id, date, timeSlot));
    }

    @PostMapping("/bookings")
    public ApiResponse<Map<String, Object>> createBooking(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(studyService.createBooking(body));
    }

    @GetMapping("/bookings/mine")
    public ApiResponse<List<Map<String, Object>>> mineBookings() {
        return ApiResponse.ok(studyService.mineBookings());
    }

    @PostMapping("/bookings/{id}/cancel")
    public ApiResponse<Void> cancelBooking(@PathVariable int id) {
        studyService.cancelBooking(id);
        return ApiResponse.ok();
    }

    @PostMapping("/bookings/{id}/checkin")
    public ApiResponse<Void> checkinBooking(@PathVariable int id) {
        studyService.checkinBooking(id);
        return ApiResponse.ok();
    }

    @GetMapping("/prediction")
    public ApiResponse<List<Map<String, Object>>> prediction() {
        return ApiResponse.ok(studyService.prediction());
    }

    @PostMapping("/classrooms")
    @RequireRole({"admin"})
    public ApiResponse<Map<String, Object>> createClassroom(@RequestBody Map<String, Object> body) {
        int id = studyService.createClassroom(body);
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", id);
        return ApiResponse.ok(m);
    }

    @PutMapping("/classrooms/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> updateClassroom(@PathVariable int id, @RequestBody Map<String, Object> body) {
        studyService.updateClassroom(id, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/classrooms/{id}")
    @RequireRole({"admin"})
    public ApiResponse<Void> deleteClassroom(@PathVariable int id) {
        studyService.deleteClassroom(id);
        return ApiResponse.ok();
    }
}
