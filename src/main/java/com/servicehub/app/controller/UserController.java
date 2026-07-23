package com.servicehub.app.controller;

import com.servicehub.app.dto.response.UserResponse;
import com.servicehub.app.security.UserPrincipal;
import com.servicehub.app.service.AuthService;
import com.servicehub.app.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User profile endpoints")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public UserResponse getMe(@AuthenticationPrincipal UserPrincipal principal) {
        return AuthService.toUserResponse(principal.getUser());
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable Long id) {
        return userService.getById(id);
    }

    @GetMapping("/technicians")
    public List<UserResponse> getTechnicians() {
        return userService.getTechnicians();
    }
}
