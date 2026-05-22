package com.lvyou.recommend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class AiTravelPlanRequest {

    @NotBlank(message = "请输入目的地")
    @Size(max = 80, message = "目的地不能超过80个字符")
    private String destination;

    @Size(max = 80, message = "出发地不能超过80个字符")
    private String departureCity;

    @Min(value = 1, message = "行程天数不能少于1天")
    @Max(value = 30, message = "行程天数不能超过30天")
    private Integer days = 3;

    @Size(max = 80, message = "出行时间不能超过80个字符")
    private String travelTime;

    @Size(max = 80, message = "出行人数不能超过80个字符")
    private String travelers;

    @Size(max = 80, message = "预算不能超过80个字符")
    private String budget;

    @Size(max = 40, message = "节奏不能超过40个字符")
    private String pace;

    @Size(max = 12, message = "偏好标签最多选择12个")
    private List<String> preferences = new ArrayList<>();

    @Size(max = 800, message = "补充需求不能超过800个字符")
    private String extraRequirements;

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public String getDepartureCity() {
        return departureCity;
    }

    public void setDepartureCity(String departureCity) {
        this.departureCity = departureCity;
    }

    public Integer getDays() {
        return days;
    }

    public void setDays(Integer days) {
        this.days = days;
    }

    public String getTravelTime() {
        return travelTime;
    }

    public void setTravelTime(String travelTime) {
        this.travelTime = travelTime;
    }

    public String getTravelers() {
        return travelers;
    }

    public void setTravelers(String travelers) {
        this.travelers = travelers;
    }

    public String getBudget() {
        return budget;
    }

    public void setBudget(String budget) {
        this.budget = budget;
    }

    public String getPace() {
        return pace;
    }

    public void setPace(String pace) {
        this.pace = pace;
    }

    public List<String> getPreferences() {
        return preferences;
    }

    public void setPreferences(List<String> preferences) {
        this.preferences = preferences == null ? new ArrayList<>() : preferences;
    }

    public String getExtraRequirements() {
        return extraRequirements;
    }

    public void setExtraRequirements(String extraRequirements) {
        this.extraRequirements = extraRequirements;
    }
}
