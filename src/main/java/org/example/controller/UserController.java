package org.example.controller;
import java.util.List;

import org.example.controller.dto.AccountCredentials;
import org.example.controller.dto.RegisterRequest;
import org.example.controller.dto.UserResponse;
import org.example.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> registerUser(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.registerUser(request));
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> loginUser(@Valid @RequestBody AccountCredentials credentials) {
        return ResponseEntity.status(HttpStatus.OK).body(userService.login(credentials));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@RequestHeader String username, @RequestHeader String password, @PathVariable Integer id) {
        AccountCredentials credentials = new AccountCredentials(username, password);
        return ResponseEntity.status(HttpStatus.OK).body(userService.getUserById(credentials, id));
    }

    @GetMapping("/getAllCustomers")
    public ResponseEntity<List<UserResponse>> getAllCustomers(@RequestHeader String username, @RequestHeader String password) {
        AccountCredentials credentials = new AccountCredentials(username, password);
        return ResponseEntity.status(HttpStatus.OK).body(userService.getAllCustomers(credentials));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public String handleBadData(IllegalArgumentException iae) {
        return iae.getMessage();
    }
}
