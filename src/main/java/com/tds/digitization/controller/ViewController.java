package com.tds.digitization.controller;

import com.tds.digitization.model.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {

    private final AuthHelper authHelper;

    public ViewController(AuthHelper authHelper) {
        this.authHelper = authHelper;
    }

    @GetMapping("/")
    public String home(HttpSession session) {
        User user = authHelper.getCurrentUser(session);
        if (user == null) {
            return "redirect:/login";
        }
        return "redirect:" + AuthHelper.defaultRouteForRole(user.getRole());
    }

    @GetMapping("/login")
    public String login() {
        return "forward:/login.html";
    }

    @GetMapping("/stats")
    public String stats() {
        return "forward:/stats.html";
    }

    @GetMapping("/archive")
    public String archive() {
        return "forward:/archive.html";
    }

    @GetMapping("/accounts")
    public String accounts() {
        return "forward:/accounts.html";
    }

    @GetMapping("/records")
    public String records() {
        return "forward:/records.html";
    }

    @GetMapping("/digitize")
    public String digitize() {
        return "forward:/digitize.html";
    }

    @GetMapping("/review")
    public String review() {
        return "forward:/review.html";
    }
}
