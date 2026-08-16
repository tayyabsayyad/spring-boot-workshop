package com.workshop.studentmanagementsystem.controller;

import com.workshop.studentmanagementsystem.service.GreetingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    private final GreetingService greetingService;

    public HomeController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }

    @GetMapping("/")
    public String home(@RequestParam(defaultValue = "Student") String name) {
        return greetingService.greet(name);
    }

}
