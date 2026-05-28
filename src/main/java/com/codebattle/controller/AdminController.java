package com.codebattle.controller;

import com.codebattle.entity.Task;
import com.codebattle.repository.LobbyRepository;
import com.codebattle.service.TaskService;
import com.codebattle.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final TaskService taskService;
    private final UserService userService;
    private final LobbyRepository lobbyRepository;

    @GetMapping
    public String index() {
        return "admin/index";
    }

    @GetMapping("/tasks")
    public String tasks(Model model) {
        model.addAttribute("tasks", taskService.findAll());
        return "admin/tasks";
    }

    @GetMapping("/tasks/new")
    public String newTaskForm(Model model) {
        model.addAttribute("task", new Task());
        return "admin/task-form";
    }

    @PostMapping("/tasks/new")
    public String createTask(@RequestParam String title,
                             @RequestParam String description,
                             @RequestParam String difficulty,
                             @RequestParam Integer timeLimit,
                             @RequestParam Integer memoryLimit,
                             @RequestParam(required = false) MultipartFile testsFile,
                             @AuthenticationPrincipal UserDetails principal,
                             Model model) {
        try {
            var author = userService.findByUsername(principal.getUsername());
            taskService.create(title, description, difficulty, timeLimit, memoryLimit, author, testsFile);
            return "redirect:/admin/tasks";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("task", new Task());
            return "admin/task-form";
        }
    }

    @GetMapping("/tasks/{id}/edit")
    public String editTaskForm(@PathVariable Long id, Model model) {
        model.addAttribute("task", taskService.findById(id));
        return "admin/task-form";
    }

    @PostMapping("/tasks/{id}/edit")
    public String updateTask(@PathVariable Long id,
                             @RequestParam String title,
                             @RequestParam String description,
                             @RequestParam String difficulty,
                             @RequestParam Integer timeLimit,
                             @RequestParam Integer memoryLimit,
                             @RequestParam(required = false) MultipartFile testsFile,
                             Model model) {
        try {
            taskService.update(id, title, description, difficulty, timeLimit, memoryLimit, testsFile);
            return "redirect:/admin/tasks";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("task", taskService.findById(id));
            return "admin/task-form";
        }
    }

    @PostMapping("/tasks/{id}/delete")
    public String deleteTask(@PathVariable Long id) {
        taskService.delete(id);
        return "redirect:/admin/tasks";
    }

    @GetMapping("/sessions")
    public String sessions(Model model) {
        model.addAttribute("lobbies", lobbyRepository.findAll());
        return "admin/sessions";
    }

    @GetMapping("/users")
    public String users(Model model) {
        var users = userService.findAll();
        long adminCount = users.stream()
            .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName().equals("ADMIN")))
            .count();
        double avgRating = users.stream()
            .mapToInt(u -> u.getRating())
            .average()
            .orElse(0);

        model.addAttribute("users", users);
        model.addAttribute("adminCount", adminCount);
        model.addAttribute("avgRating", Math.round(avgRating));
        return "admin/users";
    }
}
