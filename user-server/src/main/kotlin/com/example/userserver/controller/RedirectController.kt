package com.example.userserver.controller

import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping

@Controller
class RedirectController {

    @GetMapping("/")
    fun index() = "redirect:/admin/index.html"
}
