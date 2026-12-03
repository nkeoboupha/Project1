import org.example.controller.dto.AccountCredentials;
import org.example.controller.dto.RegisterRequest;
import org.example.controller.dto.UserResponse;
import org.example.repository.UserRepository;
import org.example.repository.entity.User;
import org.example.repository.entity.UserTypeEnum;
import org.example.service.UserService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    // ---------- registerUser ----------

    @Test
    @DisplayName("registerUser saves a new CUSTOMER when username is free")
    void registerUser_Success() {
        // Arrange
        RegisterRequest request = new RegisterRequest("roman", "pass", "Roman", "P");
        User saved = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(null);   // username not taken
        when(userRepository.save(any(User.class))).thenReturn(saved);
        // Act
        UserResponse response = userService.registerUser(request);
        // Assert
        assertEquals(1, response.getUserId());
        assertEquals("roman", response.getUsername());
        assertEquals(UserTypeEnum.CUSTOMER, response.getUserType());
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("registerUser throws when username already exists")
    void registerUser_UsernameTaken() {
        RegisterRequest request = new RegisterRequest("roman", "pass", "Roman", "P");
        User existing = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(existing);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> userService.registerUser(request));
        assertEquals("Username already exists", ex.getMessage());
        verify(userRepository, never()).save(any(User.class));   // make sure nothing got saved
    }

    // ---------- login / authenticate ----------

    @Test
    @DisplayName("login returns the user when username and password match")
    void login_Success() {
        User user = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(user);

        UserResponse response = userService.login(new AccountCredentials("roman", "pass"));

        assertEquals(1, response.getUserId());
        assertEquals("roman", response.getUsername());
    }

    @Test
    @DisplayName("login throws when password is wrong")
    void login_WrongPassword() {
        User user = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(user);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> userService.login(new AccountCredentials("roman", "wrong")));
        assertEquals("Invalid username or password", ex.getMessage());
    }

    @Test
    @DisplayName("login throws when username does not exist")
    void login_UserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> userService.login(new AccountCredentials("ghost", "pass")));
        assertEquals("Invalid username or password", ex.getMessage());
    }

    @Test
    @DisplayName("authenticate returns the User entity on valid credentials")
    void authenticate_Success() {
        User user = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(user);

        User result = userService.authenticate(new AccountCredentials("roman", "pass"));

        assertSame(user, result);
    }

    // ---------- getUserById ----------

    @Test
    @DisplayName("getUserById lets a customer view their own profile")
    void getUserById_Self() {
        User customer = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(customer);
        when(userRepository.findById(1)).thenReturn(Optional.of(customer));

        UserResponse response = userService.getUserById(new AccountCredentials("roman", "pass"), 1);

        assertEquals(1, response.getUserId());
    }

    @Test
    @DisplayName("getUserById lets an employee view any user")
    void getUserById_EmployeeViewsOther() {
        User employee = new User(2, "employee1", "pass", "Emp", "One", UserTypeEnum.EMPLOYEE);
        User customer = new User(5, "customer1", "pass", "Cust", "One", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("employee1")).thenReturn(employee);
        when(userRepository.findById(5)).thenReturn(Optional.of(customer));

        UserResponse response = userService.getUserById(new AccountCredentials("employee1", "pass"), 5);

        assertEquals(5, response.getUserId());
        assertEquals("customer1", response.getUsername());
    }

    @Test
    @DisplayName("getUserById lets an admin view any user")
    void getUserById_AdminViewsOther() {
        User admin = new User(3, "admin1", "pass", "Adm", "One", UserTypeEnum.ADMIN);
        User customer = new User(5, "customer1", "pass", "Cust", "One", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("admin1")).thenReturn(admin);
        when(userRepository.findById(5)).thenReturn(Optional.of(customer));

        UserResponse response = userService.getUserById(new AccountCredentials("admin1", "pass"), 5);

        assertEquals(5, response.getUserId());
    }

    @Test
    @DisplayName("getUserById throws when a customer tries to view someone else")
    void getUserById_CustomerViewsOther() {
        User customer = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(customer);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> userService.getUserById(new AccountCredentials("roman", "pass"), 5));
        assertEquals("Not allowed for this role CUSTOMER", ex.getMessage());
        verify(userRepository, never()).findById(anyInt());   // never even looked them up
    }

    @Test
    @DisplayName("getUserById throws when the user id does not exist")
    void getUserById_NotFound() {
        User employee = new User(2, "employee1", "pass", "Emp", "One", UserTypeEnum.EMPLOYEE);
        when(userRepository.findByUsername("employee1")).thenReturn(employee);
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> userService.getUserById(new AccountCredentials("employee1", "pass"), 99));
        assertEquals("User not found", ex.getMessage());
    }

    // ---------- getAllCustomers ----------

    @Test
    @DisplayName("getAllCustomers returns customers for an employee")
    void getAllCustomers_AsEmployee() {
        User employee = new User(2, "employee1", "pass", "Emp", "One", UserTypeEnum.EMPLOYEE);
        User c1 = new User(1, "customer1", "pass", "Cust", "One", UserTypeEnum.CUSTOMER);
        User c2 = new User(5, "customer2", "pass", "Cust", "Two", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("employee1")).thenReturn(employee);
        when(userRepository.findByUserType(UserTypeEnum.CUSTOMER)).thenReturn(List.of(c1, c2));

        List<UserResponse> result = userService.getAllCustomers(new AccountCredentials("employee1", "pass"));

        assertEquals(2, result.size());
        assertEquals("customer1", result.get(0).getUsername());
        assertEquals("customer2", result.get(1).getUsername());
    }

    @Test
    @DisplayName("getAllCustomers works for an admin")
    void getAllCustomers_AsAdmin() {
        User admin = new User(3, "admin1", "pass", "Adm", "One", UserTypeEnum.ADMIN);
        when(userRepository.findByUsername("admin1")).thenReturn(admin);
        when(userRepository.findByUserType(UserTypeEnum.CUSTOMER)).thenReturn(List.of());

        List<UserResponse> result = userService.getAllCustomers(new AccountCredentials("admin1", "pass"));

        assertEquals(0, result.size());
    }

    @Test
    @DisplayName("getAllCustomers throws for a customer")
    void getAllCustomers_AsCustomer() {
        User customer = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(customer);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> userService.getAllCustomers(new AccountCredentials("roman", "pass")));
        assertEquals("Not allowed for this role CUSTOMER", ex.getMessage());
        verify(userRepository, never()).findByUserType(any());
    }

    // ---------- findUserByUsername ----------

    @Test
    @DisplayName("findUserByUsername returns the user when it exists")
    void findUserByUsername_Found() {
        User user = new User(1, "roman", "pass", "Roman", "P", UserTypeEnum.CUSTOMER);
        when(userRepository.findByUsername("roman")).thenReturn(user);

        assertSame(user, userService.findUserByUsername("roman"));
    }

    @Test
    @DisplayName("findUserByUsername throws when the user does not exist")
    void findUserByUsername_NotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> userService.findUserByUsername("ghost"));
        assertEquals("User not found", ex.getMessage());
    }
}
