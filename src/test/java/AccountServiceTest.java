import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.example.service.AccountService;
import org.example.service.UserService;
import org.example.repository.AccountRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;

import org.example.controller.dto.AccountCredentials;
import org.example.controller.dto.AccountResponse;
import org.example.controller.dto.AlterAccountRequest;
import org.example.controller.dto.ApplicationRequest;
import org.example.controller.dto.DebitOrCreditRequest;
import org.example.controller.dto.TransferRequest;
import org.example.repository.AccountRepository;
import org.example.repository.entity.Account;
import org.example.repository.entity.AccountStatusEnum;
import org.example.repository.entity.User;
import org.example.repository.entity.UserTypeEnum;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;

@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {
    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private AccountService accountService;

    @Test
    @DisplayName("cancelAccount should be successful when account exists and user is admin")
    void cancelAccount_Success(){
        //Arrange
        AccountCredentials adminCredentials = new AccountCredentials("admin", "admin");
        User admin = new User(1, "admin", "admin", "admin", "admin", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        Account accountToReturn = new Account(2, AccountStatusEnum.APPROVED);
        when(accountRepository.findById(2)).thenReturn(Optional.of(accountToReturn));
        //Act
        AccountResponse accountResponse = accountService.cancelAccount(adminCredentials, 2);
        //Assert
        assertEquals(AccountStatusEnum.CANCELLED, accountResponse.getStatus());
        assertEquals(2, accountResponse.getAccountId());
        assertEquals(BigDecimal.ZERO, accountResponse.getBalance());
        verify(userService).authenticate(any(AccountCredentials.class));
        verify(accountRepository).findById(2);
    }

    @Test
    @DisplayName("cancelAccount should throw IllegalArgumentException if credentials don't belong to an admin")
    void cancelAccount_NotAdmin(){
        AccountCredentials employeeCredentials = new AccountCredentials ("employee", "password");
        User employee = new User(1, "employee", "password", "employee", "employee", UserTypeEnum.EMPLOYEE);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(employee);

        assertThrows(IllegalArgumentException.class, () -> accountService.cancelAccount(employeeCredentials, 2));
        verify(userService).authenticate(any(AccountCredentials.class));
    }

    @Test
    @DisplayName("cancelAccount should throw IllegalArgumentException if account already denied")
    void cancelAccount_AlreadyDenied(){
        //Arrange
        AccountCredentials adminCredentials = new AccountCredentials("admin", "admin");
        User admin = new User(1, "admin", "admin", "admin", "admin", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        Account deniedAccount = new Account(2, AccountStatusEnum.DENIED);
        when(accountRepository.findById(2)).thenReturn(Optional.of(deniedAccount));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.cancelAccount(adminCredentials, 2));
        verify(userService).authenticate(any(AccountCredentials.class));
        verify(accountRepository).findById(2);
    }
    @Test
    @DisplayName("cancelAccount should throw IllegalArgumentException if account already cancelled")
    void cancelAccount_AlreadyCancelled(){
        //Arrange
        AccountCredentials adminCredentials = new AccountCredentials("admin", "admin");
        User admin = new User(1, "admin", "admin", "admin", "admin", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        Account cancelledAccount = new Account(2, AccountStatusEnum.CANCELLED);
        when(accountRepository.findById(2)).thenReturn(Optional.of(cancelledAccount));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.cancelAccount(adminCredentials, 2));
        verify(userService).authenticate(any(AccountCredentials.class));
        verify(accountRepository).findById(2);
    }

    @Test
    @DisplayName("cancelAccount should throw IllegalArgumentException when balance is not 0")
    void cancelAccount(){
        //Arrange
        AccountCredentials adminCredentials = new AccountCredentials("admin", "admin");
        User admin = new User(1, "admin", "admin", "admin", "admin", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        Account fundedAccount = new Account(2, AccountStatusEnum.APPROVED);
        fundedAccount.setBalance(new BigDecimal(1.0));
        when(accountRepository.findById(2)).thenReturn(Optional.of(fundedAccount));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.cancelAccount(adminCredentials, 2));
        verify(userService).authenticate(any(AccountCredentials.class));
        verify(accountRepository).findById(2);
    }

    @Test
    @DisplayName("transfer should be successful if the customer owns both accounts")
    void transfer_Success_CustomerOwnsAccounts(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("customer1", "password", 2, 1.0);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        Account accountTo = new Account(2, AccountStatusEnum.APPROVED);
        User accountOwner = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        Set<User> accountOwners = new HashSet<>();
        accountOwners.add(accountOwner);
        accountFrom.setUsers(accountOwners);
        accountTo.setUsers(accountOwners);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(accountOwner);
        when(accountRepository.findById(1)).thenReturn(Optional.of(accountFrom));
        when(accountRepository.findById(2)).thenReturn(Optional.of(accountTo));
        //Act
        AccountResponse response = accountService.transfer(transferRequest, accountIdFrom);
        //Verify
        assertEquals(1, response.getAccountId());
        assertEquals(AccountStatusEnum.APPROVED, response.getStatus());
        assertEquals(BigDecimal.valueOf(9.0), response.getBalance());
        assertTrue(response.getOwners().contains("customer1"));
    }
    @Test
    @DisplayName("transfer should be successful if an admin makes the request")
    void transfer_Success_AdminMakesRequest(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, 1.0);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        Account accountTo = new Account(2, AccountStatusEnum.APPROVED);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(accountFrom));
        when(accountRepository.findById(2)).thenReturn(Optional.of(accountTo));
        //Act
        AccountResponse response = accountService.transfer(transferRequest, accountIdFrom);
        //Verify
        assertEquals(1, response.getAccountId());
        assertEquals(AccountStatusEnum.APPROVED, response.getStatus());
        assertEquals(BigDecimal.valueOf(9.0), response.getBalance());
    }

    @Test
    @DisplayName("transfer should throw if destination id same as source id")
    void transfer_SameAccount(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("customer1", "password", 1, 1.0);
        User accountOwner = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(accountOwner);
        //Act
        //Verify
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
        verify(userService).authenticate(any(AccountCredentials.class));
    }

    @Test
    @DisplayName("transfer should throw if amount specified to more than 2 decimal places")
    void transfer_MoreThanTwoDecimalPlaces(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, 1.001);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        Account accountTo = new Account(2, AccountStatusEnum.APPROVED);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("transfer should throw if amount is negative")
    void transfer_NegativeAmount(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, -1.0);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        Account accountTo = new Account(2, AccountStatusEnum.APPROVED);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("transfer should throw if source account has insufficient funds")
    void transfer_InsufficientFunds(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, 100.00);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        Account accountTo = new Account(2, AccountStatusEnum.APPROVED);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(accountFrom));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("transfer should throw if source account not approved")
    void transfer_SourceAccountNotApproved(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, 1.00);
        Account accountFrom = new Account(1, AccountStatusEnum.DENIED);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(accountFrom));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("transfer should throw if destination account not approved")
    void transfer_DestinationNotApproved(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, 1.0);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        Account accountTo = new Account(2, AccountStatusEnum.DENIED);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(accountFrom));
        when(accountRepository.findById(2)).thenReturn(Optional.of(accountTo));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("transfer should throw if destination account does not exist")
    void transfer_DestinationAccountDoesntExist(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, 1.0);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(accountFrom));
        when(accountRepository.findById(2)).thenReturn(Optional.empty());
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("transfer should throw if source account does not exist")
    void transfer_SourceAccountDoesntExist(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("admin1", "password", 2, 1.0);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.empty());
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("transfer should throw if customer does not own source account")
    void transfer_CustomerDoesNotOwnSourceAccount(){
        //Arrange
        Integer accountIdFrom = 1;
        TransferRequest transferRequest = new TransferRequest("customer1", "password", 2, 1.0);
        Account accountFrom = new Account(1, AccountStatusEnum.APPROVED);
        accountFrom.setBalance(BigDecimal.valueOf(10));
        Account accountTo = new Account(2, AccountStatusEnum.APPROVED);
        User accountOwner = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        accountTo.setUsers(new HashSet<>());
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(accountOwner);
        when(accountRepository.findById(1)).thenReturn(Optional.of(accountFrom));
        //Act
        //Verify
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(transferRequest, accountIdFrom));
    }

    @Test
    @DisplayName("withdraw should be successful if customer owns account")
    void withdraw_Success_CustomerOwnsAccount(){
        //Arrange
        Integer accountId = 1;
        DebitOrCreditRequest debitRequest =
                new DebitOrCreditRequest("customer1", "password", 1.00);
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        account.setBalance(BigDecimal.valueOf(10.00));
        User customer = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        account.getUsers().add(customer);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(customer);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        AccountResponse response = accountService.withdraw(debitRequest, accountId);
        //Assert
        assertEquals(BigDecimal.valueOf(9.00), response.getBalance());
        assertEquals(1, response.getAccountId());
        assertEquals(AccountStatusEnum.APPROVED, response.getStatus());
    }

    @Test
    @DisplayName("withdraw should be successful if initiated by admin")
    void withdraw_Success_AdminInitiates(){
        //Arrange
        Integer accountId = 1;
        DebitOrCreditRequest debitRequest =
                new DebitOrCreditRequest("admin1", "password", 1.00);
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        account.setBalance(BigDecimal.valueOf(10.00));
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        AccountResponse response = accountService.withdraw(debitRequest, accountId);
        //Assert
        assertEquals(BigDecimal.valueOf(9.00), response.getBalance());
        assertEquals(1, response.getAccountId());
        assertEquals(AccountStatusEnum.APPROVED, response.getStatus());
    }

    @Test
    @DisplayName("withdraw should throw if there are insufficient funds")
    void withdraw_InsufficientFunds(){
        //Arrange
        Integer accountId = 1;
        DebitOrCreditRequest debitRequest =
                new DebitOrCreditRequest("admin1", "password", 100.00);
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        account.setBalance(BigDecimal.valueOf(10.00));
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(debitRequest, accountId));
    }

    @Test
    @DisplayName("withdraw should throw if a negative amount is given")
    void withdraw_NegativeDebit(){
        //Arrange
        Integer accountId = 1;
        DebitOrCreditRequest debitRequest =
                new DebitOrCreditRequest("admin1", "password", -1.00);
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        account.setBalance(BigDecimal.valueOf(10.00));
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        //Act
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(debitRequest, accountId));
    }

    @Test
    @DisplayName("withdraw should throw if more than 2 places after the decimal are used")
    void withdraw_MoreThanTwoDecimalPlaces(){
        //Arrange
        Integer accountId = 1;
        DebitOrCreditRequest debitRequest =
                new DebitOrCreditRequest("admin1", "password", 1.001);
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        account.setBalance(BigDecimal.valueOf(10.00));
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        //Act
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(debitRequest, accountId));
    }

    @Test
    @DisplayName("withdraw should throw if customer does not own account")
    void withdraw_CustomerDoesNotOwnAccount(){
        //Arrange
        Integer accountId = 1;
        DebitOrCreditRequest debitRequest =
                new DebitOrCreditRequest("customer1", "password", 1.00);
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        account.setBalance(BigDecimal.valueOf(10.00));
        User customer = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(customer);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(debitRequest, accountId));
    }

    @Test
    @DisplayName("deposit should succeed if customer owns account")
    void deposit_Success_CustomerOwnsAccount(){
        //Arrange
        Integer accountId = 1;
        DebitOrCreditRequest creditRequest =
                new DebitOrCreditRequest("customer1", "password", 1.00);
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        account.setBalance(BigDecimal.valueOf(10.00));
        User customer = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        account.getUsers().add(customer);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(customer);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        AccountResponse response = accountService.deposit(creditRequest, accountId);
        //Assert
        assertEquals(BigDecimal.valueOf(11.00), response.getBalance());
        assertEquals(1, response.getAccountId());
        assertEquals(AccountStatusEnum.APPROVED, response.getStatus());
    }

    @Test
    @DisplayName("denyAccount should succeed if account is pending")
    void denyAccount_Success(){
        //Arrange
        Account account = new Account(1, AccountStatusEnum.PENDING);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        AlterAccountRequest aar = new AlterAccountRequest("admin1", "password");
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        AccountResponse response = accountService.denyAccount(aar, 1);
        //Assert
        assertEquals(AccountStatusEnum.DENIED, response.getStatus());
    }

    @Test
    @DisplayName("approveAccount should not succeed if account is not pending")
    void acceptAccount_Success(){
        //Arrange
        Account account = new Account(1, AccountStatusEnum.PENDING);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        AlterAccountRequest aar = new AlterAccountRequest("admin1", "password");
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        AccountResponse response = accountService.approveAccount(aar, 1);
        //Assert
        assertEquals(AccountStatusEnum.APPROVED, response.getStatus());
    }

    @Test
    @DisplayName("approveAccount should not succeed if account is not pending")
    void acceptAccount_NotPending(){
        //Arrange
        Account account = new Account(1, AccountStatusEnum.APPROVED);
        User admin = new User(1, "admin1", "password", "admin", "one", UserTypeEnum.ADMIN);
        AlterAccountRequest aar = new AlterAccountRequest("admin1", "password");
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findById(1)).thenReturn(Optional.of(account));
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.approveAccount(aar, 1));
    }

    @Test
    @DisplayName("getAllAccounts should return list of account responses")
    void getAllAccounts_Success(){
        AccountCredentials ac = new AccountCredentials("admin1", "password");
        User admin = new User(1, "admin1", "password", "admin", "admin", UserTypeEnum.ADMIN);
        List<Account> accountsFromRepository = new ArrayList<>();
        accountsFromRepository.add(new Account(1, AccountStatusEnum.DENIED));
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(admin);
        when(accountRepository.findAll()).thenReturn(accountsFromRepository);
        //Act
        List<AccountResponse> accounts = accountService.getAllAccounts(ac);
        //Assert
        assertEquals(1, accounts.size());
        assertEquals(AccountStatusEnum.DENIED, accounts.get(0).getStatus());
        assertEquals(1, accounts.get(0).getAccountId());
    }
    @Test
    @DisplayName("getAllAccounts throw if user is not an employee or admin")
    void getAllAccounts_NotAuthorized(){
        AccountCredentials ac = new AccountCredentials("customer1", "password");
        User customer = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(customer);
        //Act
        //Assert
        assertThrows(IllegalArgumentException.class, () -> accountService.getAllAccounts(ac));
    }
    @Test
    @DisplayName("apply for account should succeed if customer exists")
    void applyForAccount_Success(){
        User customer = new User(1, "customer1", "password", "customer", "one", UserTypeEnum.CUSTOMER);
        ApplicationRequest applicationRequest = new ApplicationRequest("customer1", "password", new ArrayList<>());
        when(userService.authenticate(any(AccountCredentials.class))).thenReturn(customer);
        when(accountRepository.save(any(Account.class))).thenReturn(new Account(1, AccountStatusEnum.PENDING));
        //Act
        AccountResponse response = accountService.applyForAccount(applicationRequest);
        //Assert
        assertEquals(AccountStatusEnum.PENDING, response.getStatus());
        assertEquals(BigDecimal.valueOf(0), response.getBalance());
        assertEquals(1, response.getAccountId());
        assertEquals(1, response.getOwners().size());
    }
}
