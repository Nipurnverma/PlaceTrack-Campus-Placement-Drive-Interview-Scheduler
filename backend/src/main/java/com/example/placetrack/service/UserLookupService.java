package com.example.placetrack.service;

import com.example.placetrack.exception.ResourceNotFoundException;
import com.example.placetrack.model.entity.StudentProfile;
import com.example.placetrack.model.entity.UserAccount;
import com.example.placetrack.model.enums.UserType;
import com.example.placetrack.repository.StudentProfileRepository;
import com.example.placetrack.repository.UserAccountRepository;
import org.springframework.stereotype.Service;

@Service
public class UserLookupService {
    private final UserAccountRepository users;
    private final StudentProfileRepository profiles;
    public UserLookupService(UserAccountRepository users, StudentProfileRepository profiles) {
        this.users = users; this.profiles = profiles;
    }
    public UserAccount user(Long id) {
        if (id == null) throw new IllegalArgumentException("X-User-Id header is required for this action.");
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
    public StudentProfile profile(Long userId) {
        return profiles.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Student profile not found: " + userId));
    }
    public UserAccount requireType(Long id, UserType required) {
        UserAccount user = user(id);
        if (user.getUserType() != required) throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.FORBIDDEN, "Only " + required + " users can perform this action.");
        return user;
    }
}
