package com.workshop.studentmanagementsystem.service;

import org.springframework.stereotype.Service;

@Service
public class EnglishGreetingService implements GreetingService {

    @Override
    public String greet(String name) {
        return "Hello, " + name + "! Welcome to the Student Management System.";
    }

}
