package com.aquasense.controller;

import com.aquasense.service.DashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/resumo")
    public Map<String, Object> resumo() {

        Map<String, Object> map = new HashMap<>();

        map.put("mediaTemperatura", service.mediaTemperatura());
        map.put("totalAlertas", service.totalAlertas());
        map.put("qualidadeMedia", service.qualidadeMedia());
        map.put("statusSistema", service.statusSistema());

        return map;
    }
}