package com.example.backend;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/")
    public String hello() {
        return "Hello from backend";
    }

    @GetMapping("/healthz")
    public String healthz() {
        return "ok";
    }
}
