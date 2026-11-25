package org.example.service;

import org.example.controller.dto.AccountCredentials;
import org.example.controller.dto.RegisterRequest;
import org.example.controller.dto.UserResponse;
import org.example.repository.UserRepository;
import org.example.repository.entity.User;
import org.example.repository.entity.UserTypeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service 
public class UserService {
    private final UserRepository userRepository;

    @Autowired 
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse registerUser(RegisterRequest request) {
        User existingUser = userRepository.findByUsername(request.getUsername());
        if (existingUser != null) {
            throw new IllegalArgumentException("Username already exists");
        }
        User newUser = new User();
        newUser.setUsername(request.getUsername());
        newUser.setPassword(request.getPassword());
        newUser.setFname(request.getFname());
        newUser.setLname(request.getLname());
        newUser.setUserType(UserTypeEnum.CUSTOMER); // public registration defaults to CUSTOMER
        
        User savedUser = userRepository.save(newUser);
        return new UserResponse(
            savedUser.getUserId(),
            savedUser.getUsername(),
            savedUser.getFname(),
            savedUser.getLname(),
            savedUser.getUserType()
        );
    }

    public UserResponse login(AccountCredentials credentials) {
        User user = userRepository.findByUsername(credentials.getUsername());
        if (user == null || !user.getPassword().equals(credentials.getPassword())) {
            throw new IllegalArgumentException("Invalid username or password");
        }
        return new UserResponse(
            user.getUserId(),
            user.getUsername(),
            user.getFname(),
            user.getLname(),
            user.getUserType()
        );
    }
    
    public UserResponse getUserById(Integer userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }
        return new UserResponse(
            user.getUserId(),
            user.getUsername(),
            user.getFname(),
            user.getLname(),
            user.getUserType()
        );
    }
}
