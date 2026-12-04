package com.example.demo.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class Controleur {

    @RequestMapping("/")
    String index() {
        return "index";
    }

    @RequestMapping("/page1")
    String page1() {
        return "page1";
    }

    @RequestMapping("/page2")
    String page2() {
        return "page2";
    }
}
