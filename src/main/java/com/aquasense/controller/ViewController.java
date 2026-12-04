package com.aquasense.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Telas de monitoramento. */
@Controller
public class ViewController {

    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard";
    }

    @GetMapping("/diretor")
    public String diretorRedirect() {
        return "redirect:/home";
    }

    @GetMapping("/alertas")
    public String alertas() {
        return "alertas";
    }
}
