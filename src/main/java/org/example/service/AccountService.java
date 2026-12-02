package org.example.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service 
public class AccountService {
    private final AccountRepository accountRepository;
    private final UserService userService;

    public AccountService(AccountRepository accountRepository, UserService userService) {
        this.accountRepository = accountRepository;
        this.userService = userService;
    }

    @Transactional
    public AccountResponse applyForAccount(ApplicationRequest request) {
        AccountCredentials credentials = new AccountCredentials(request.getUsername(), request.getPassword());
        User applicant = userService.authenticate(credentials);

        Account newAccount = new Account();
        newAccount.setStatus(AccountStatusEnum.PENDING);
        Account savedAccount = accountRepository.save(newAccount);

        applicant.getAccounts().add(savedAccount);
        savedAccount.getUsers().add(applicant);

        if (request.getJointUsernames() != null) {
            for (String jointUsername : request.getJointUsernames()) {
                User jointUser = userService.findUserByUsername(jointUsername);
                jointUser.getAccounts().add(savedAccount);
                savedAccount.getUsers().add(jointUser);
            }
        }
        return toResponse(savedAccount);
    }


     // Lists every account in the bank. EMPLOYEE or ADMIN only.     
    @Transactional(readOnly = true)
    public List<AccountResponse> getAllAccounts(AccountCredentials credentials) {
        User user = userService.authenticate(credentials);
        if (user.getUserType() != UserTypeEnum.ADMIN && user.getUserType() != UserTypeEnum.EMPLOYEE) {
            throw new IllegalArgumentException("Not allowed for this role " + user.getUserType());
        }
        return accountRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public AccountResponse approveAccount(AlterAccountRequest request) {
        return changePendingStatus(request, AccountStatusEnum.APPROVED);
    }

    @Transactional
    public AccountResponse denyAccount(AlterAccountRequest request) {
        return changePendingStatus(request, AccountStatusEnum.DENIED);
    }

    @Transactional
    public AccountResponse deposit(DebitOrCreditRequest request, Integer accountId) {
        User user = userService.authenticate(new AccountCredentials(request.getUsername(), request.getPassword()));

        BigDecimal amount = BigDecimal.valueOf(request.getAmount());
        validateAmount(amount);

        Account account = doesUserHaveAccess(user, accountId);
        account.setBalance(account.getBalance().add(amount));
        
        return toResponse(account);
    }   

    @Transactional
    public AccountResponse withdraw(DebitOrCreditRequest request, Integer accountId) {
        User user = userService.authenticate(new AccountCredentials(request.getUsername(), request.getPassword()));

        BigDecimal amount = BigDecimal.valueOf(request.getAmount());
        validateAmount(amount);

        Account account = doesUserHaveAccess(user, accountId);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }
        account.setBalance(account.getBalance().subtract(amount));
        
        return toResponse(account);
    }  

    @Transactional
    public AccountResponse transfer(TransferRequest request, Integer fromAccountId) {
        User user = userService.authenticate(new AccountCredentials(request.getUsername(), request.getPassword()));

        BigDecimal amount = BigDecimal.valueOf(request.getAmount());
        validateAmount(amount);

        if (fromAccountId.equals(request.getAccountIdTo())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        Account fromAccount = doesUserHaveAccess(user, fromAccountId);
        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }

        Account toAccount = accountRepository.findById(request.getAccountIdTo())
            .orElseThrow(() -> new IllegalArgumentException("Destination account not found"));
        if (toAccount.getStatus() != AccountStatusEnum.APPROVED) {
            throw new IllegalArgumentException("Destination account is not active");
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(amount));
        toAccount.setBalance(toAccount.getBalance().add(amount));

        return toResponse(fromAccount);
    }

    @Transactional 
    public AccountResponse cancelAccount(AlterAccountRequest request) {
        User user = userService.authenticate(new AccountCredentials(request.getUsername(), request.getPassword()));

        if (user.getUserType() != UserTypeEnum.ADMIN) {
            throw new IllegalArgumentException("Only admin can cancel accounts");
        }

        Account account = accountRepository.findById(request.getAccountId())
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));        

        if (account.getStatus() != AccountStatusEnum.APPROVED && account.getStatus() != AccountStatusEnum.PENDING) {
            throw new IllegalArgumentException("Only approved or pending accounts can be cancelled");
        }

        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalArgumentException("Account balance must be zero before cancelling");
        }

        account.setStatus(AccountStatusEnum.CANCELLED);
        return toResponse(account);
    }

    // helpers
    private Account doesUserHaveAccess(User user, Integer accountId) {
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        boolean isOwner = account.getUsers().contains(user);
        boolean isAdmin = user.getUserType() == UserTypeEnum.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new IllegalArgumentException("User does not have access to this account");
        }
        if (account.getStatus() != AccountStatusEnum.APPROVED) {
            throw new IllegalArgumentException("Account is not approved.");
        }
        return account;
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (amount.scale() > 2) {
            throw new IllegalArgumentException("Amount cannot have more than 2 decimal places");
        }
    }

    private AccountResponse changePendingStatus(AlterAccountRequest request, AccountStatusEnum newStatus) {
        AccountCredentials credentials = new AccountCredentials(request.getUsername(), request.getPassword());
        User user = userService.authenticate(credentials);

        if (user.getUserType() != UserTypeEnum.ADMIN && user.getUserType() != UserTypeEnum.EMPLOYEE) {
            throw new IllegalArgumentException("Not allowed for this role " + user.getUserType());            
        }
        Account account = accountRepository.findById(request.getAccountId())
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        if (account.getStatus() != AccountStatusEnum.PENDING) {
            throw new IllegalArgumentException("Only pending accounts can be changed");
        }
        
        account.setStatus(newStatus);
        return toResponse(account);
    }

    private AccountResponse toResponse(Account account) {
        List<String> owners = account.getUsers().stream()
            .map(User::getUsername)
            .toList();

        return new AccountResponse(
            account.getAccountId(),
            account.getStatus(),
            account.getBalance(),
            owners
        );
    }


}
