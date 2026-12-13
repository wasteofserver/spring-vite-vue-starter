package com.castro.castro_modulith.hello;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class HelloController {


    HelloController() {
    }

    @GetMapping("/")
    String index() {
        return "hello/templates/hello_index";
    }

    @GetMapping("/exception")
    String exception() {
        throw new ArithmeticException("could not calculate");
    }

    @GetMapping("/sentry-test")
    public String sentryTest() throws Exception {
        throw new RuntimeException("Sentry test exception");
    }

}
