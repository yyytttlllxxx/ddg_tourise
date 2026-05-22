package com.lvyou.recommend.controller;

import com.lvyou.recommend.dto.AiTravelPlanRequest;
import com.lvyou.recommend.service.impl.AiTravelPlanService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiTravelPlanService aiTravelPlanService;

    public AiController(AiTravelPlanService aiTravelPlanService) {
        this.aiTravelPlanService = aiTravelPlanService;
    }

    @PostMapping("/travel-plan")
    public Map<String, Object> travelPlan(@Valid @RequestBody AiTravelPlanRequest payload) {
        return aiTravelPlanService.generatePlan(payload);
    }

    @PostMapping(value = "/travel-plan/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter travelPlanStream(@Valid @RequestBody AiTravelPlanRequest payload) {
        return aiTravelPlanService.streamPlan(payload);
    }
}
