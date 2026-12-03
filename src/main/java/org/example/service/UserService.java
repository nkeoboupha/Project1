package org.example.service;

import java.util.List;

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
        return toResponse(savedUser);
    }

    public UserResponse login(AccountCredentials credentials) {
        User user = authenticate(credentials);
        return toResponse(user);
    }
    
    public UserResponse getUserById(AccountCredentials credentials, Integer userId) {
        User requestingUser = authenticate(credentials);
        boolean isAdminOrEmployee = requestingUser.getUserType() == UserTypeEnum.ADMIN || requestingUser.getUserType() == UserTypeEnum.EMPLOYEE;
        boolean isRequestingOwnData = requestingUser.getUserId().equals(userId);
        if (!isAdminOrEmployee && !isRequestingOwnData) {
            throw new IllegalArgumentException("Not allowed for this role " + requestingUser.getUserType());
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return toResponse(user);
    }

    public List<UserResponse> getAllCustomers(AccountCredentials credentials) {
        User requestingUser = authenticate(credentials);
        if (requestingUser.getUserType() != UserTypeEnum.ADMIN && requestingUser.getUserType() != UserTypeEnum.EMPLOYEE) {
            throw new IllegalArgumentException("Not allowed for this role " + requestingUser.getUserType());
        }
        List<User> customers = userRepository.findByUserType(UserTypeEnum.CUSTOMER);
        return customers.stream().map(this::toResponse).toList();
    }
    /**
     * Authenticates a user based on the provided account credentials.
     * This method is intended for internal use only, as it returns the User entity.
     * 
     * Needed for AccountService to authenticate users based on their credentials.
     * 
     * @param credentials the account credentials containing username and password
     * @return the authenticated User entity
     * @throws IllegalArgumentException if the username or password is invalid
     */
    public User authenticate(AccountCredentials credentials) {
        User user = userRepository.findByUsername(credentials.getUsername());
        if (user == null || !user.getPassword().equals(credentials.getPassword())) {
            throw new IllegalArgumentException("Invalid username or password");
        }
        return user;
    }

    public User findUserByUsername(String username) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }
        return user;
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
            user.getUserId(),
            user.getUsername(),
            user.getFname(),
            user.getLname(),
            user.getUserType()
        );
    }
}
