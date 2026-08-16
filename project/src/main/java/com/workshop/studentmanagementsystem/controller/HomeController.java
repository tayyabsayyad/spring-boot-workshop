package com.workshop.studentmanagementsystem.controller;

import com.workshop.studentmanagementsystem.service.GreetingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    private final GreetingService greetingService;

    public HomeController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }

    @GetMapping("/")
    public String home(@RequestParam(defaultValue = "Student") String name, Model model) {
        model.addAttribute("greeting", greetingService.greet(name));
        return "index";
    }

}
