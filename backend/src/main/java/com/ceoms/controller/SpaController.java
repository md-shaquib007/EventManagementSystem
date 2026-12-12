package com.ceoms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React SPA routes to static /index.html when frontend assets are bundled inside the JAR.
 */
@Controller
public class SpaController {

    @GetMapping(value = {
            "/",
            "/login",
            "/register",
            "/dashboard",
            "/events",
            "/events/new",
            "/events/{id:[0-9]+}",
            "/calendar",
            "/media",
            "/notifications",
            "/profile",
            "/settings",
            "/bills",
            "/attendance",
            "/reports",
            "/departments",
            "/audit",
            "/users",
            "/budgets"
    })
    public String forwardSpa() {
        return "forward:/index.html";
    }
}
