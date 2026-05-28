package com.codebattle.controller;

import com.codebattle.repository.MatchRepository;
import com.codebattle.repository.UserRepository;
import com.codebattle.service.UserService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            HttpSession session,
                            Model model) {
        if (error != null) {
            Object ex = session.getAttribute("SPRING_SECURITY_LAST_EXCEPTION");
            if (ex instanceof UsernameNotFoundException) {
                model.addAttribute("error", "Пользователь с таким логином не найден");
            } else if (ex instanceof BadCredentialsException) {
                model.addAttribute("error", "Неверный пароль");
            } else {
                model.addAttribute("error", "Неверный логин или пароль");
            }
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           Model model) {

        if (!username.matches("[a-zA-Z]+")) {
            model.addAttribute("error", "Имя пользователя должно содержать только латинские буквы без цифр");
            model.addAttribute("username", username);
            return "auth/register";
        }

        if (password.length() < 8) {
            model.addAttribute("error", "Пароль должен быть не короче 8 символов");
            model.addAttribute("username", username);
            return "auth/register";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Пароли не совпадают");
            model.addAttribute("username", username);
            return "auth/register";
        }

        try {
            userService.register(username, password);
            return "redirect:/login";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            return "auth/register";
        }
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("username", principal.getUsername());
        boolean isAdmin = principal.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);

        var top = userRepository.findAll(
            PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "rating"))
        ).getContent();
        model.addAttribute("leaderboard", top);

        var currentUser = userRepository.findByUsername(principal.getUsername()).orElse(null);
        if (currentUser != null) {
            var recentMatches = matchRepository.findMatchesByUser(currentUser)
                .stream().limit(5).toList();
            model.addAttribute("recentMatches", recentMatches);
            model.addAttribute("currentUser", currentUser);
        }

        return "dashboard";
    }

    @PostMapping("/dashboard")
    public String dashboardAction(@RequestParam String action) {
        if ("create-session".equals(action)) return "redirect:/lobby/create";
        if ("join-session".equals(action))   return "redirect:/lobby/join";
        return "redirect:/dashboard";
    }
}
