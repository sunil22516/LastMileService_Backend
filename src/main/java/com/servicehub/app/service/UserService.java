package com.servicehub.app.service;

import com.servicehub.app.dto.response.UserResponse;
import com.servicehub.app.entity.Role;
import com.servicehub.app.entity.User;
import com.servicehub.app.exception.ResourceNotFoundException;
import com.servicehub.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User getEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    public User getEntityByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    public UserResponse getById(Long id) {
        return AuthService.toUserResponse(getEntityById(id));
    }

    public List<UserResponse> getTechnicians() {
        return userRepository.findByRole(Role.TECHNICIAN).stream()
                .map(AuthService::toUserResponse)
                .toList();
    }
}
