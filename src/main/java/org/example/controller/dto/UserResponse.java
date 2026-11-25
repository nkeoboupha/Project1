package org.example.controller.dto;

import org.example.repository.entity.UserTypeEnum;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    // used in UserService for returning user details after registration
    // can be used to return public view of the user without password
    private Integer userId;
    private String username;
    private String fname;
    private String lname;
    private UserTypeEnum userType;
}

