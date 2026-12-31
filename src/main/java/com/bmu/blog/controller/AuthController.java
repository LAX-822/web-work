package com.bmu.blog.controller;

import com.bmu.blog.annotation.LogOperation;
import com.bmu.blog.dto.RegisterRequest;
import com.bmu.blog.entity.User;
import com.bmu.blog.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 用户登录与注册认证控制器
 */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(@ModelAttribute(name = "currentUser", binding = false) User currentUser) {
        if (currentUser != null) {
            return "redirect:/";
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(@ModelAttribute(name = "currentUser", binding = false) User currentUser, Model model) {
        if (currentUser != null) {
            return "redirect:/";
        }
        model.addAttribute("registerForm", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    @LogOperation(module = "用户认证", action = "注册新用户账号")
    public String doRegister(@Valid @ModelAttribute("registerForm") RegisterRequest registerForm,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            userService.register(registerForm);
            redirectAttributes.addFlashAttribute("successMessage", "账号注册成功！请登录开始创作。");
            return "redirect:/login?registered=true";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("registerError", ex.getMessage());
            return "auth/register";
        }
    }
}
