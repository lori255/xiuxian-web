package com.xiuxian.game.common.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    @GetMapping({
            "/",
            "/login",
            "/character",
            "/battle",
            "/explore",
            "/world",
            "/inventory",
            "/professions",
            "/skills",
            "/achievements",
            "/records",
            "/chronicle",
            "/rankings",
            "/sect",
            "/long-tasks",
            "/facilities",
            "/market",
            "/social",
            "/chat",
            "/secret-realm",
            "/admin/resources"
    })
    public String index() {
        return "forward:/index.html";
    }
}
