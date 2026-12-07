package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.UserView;
import com.example.placetrack.mapper.UserMapper;
import com.example.placetrack.repository.UserAccountRepository;
import org.springframework.web.bind.annotation.*;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserAccountRepository users;
    private final UserMapper mapper;
    public UserController(UserAccountRepository users, UserMapper mapper) { this.users = users; this.mapper = mapper; }
    @GetMapping public List<UserView> list() {
        return users.findAll().stream().sorted(Comparator.comparing(u -> u.getUserType().name() + u.getFullName())).map(mapper::toView).toList();
    }
}
