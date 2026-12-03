package org.example.repository;

import java.util.List;

import org.example.repository.entity.User;
import org.example.repository.entity.UserTypeEnum;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Integer> {

    User findByUsername(String username);

    public List<User> findByUserType(UserTypeEnum userTypeEnum);
}
