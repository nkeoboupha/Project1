package org.example.service;

import java.util.List;

import org.example.controller.dto.AccountCredentials;
import org.example.controller.dto.AccountResponse;
import org.example.controller.dto.AlterAccountRequest;
import org.example.controller.dto.ApplicationRequest;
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
        // check the applicant's password; authenticate returns the logged-in user
        AccountCredentials credentials = new AccountCredentials(request.getUsername(), request.getPassword());
        User applicant = userService.authenticate(credentials);

        // new account starts PENDING with a zero balance
        Account newAccount = new Account();
        newAccount.setStatus(AccountStatusEnum.PENDING);
        Account savedAccount = accountRepository.save(newAccount);

        // link the applicant (both sides: User side is what JPA saves)
        applicant.getAccounts().add(savedAccount);
        savedAccount.getUsers().add(applicant);

        // link any joint holders the same way
        if (request.getJointUsernames() != null) {
            for (String jointUsername : request.getJointUsernames()) {
                User jointUser = userService.findUserByUsername(jointUsername);
                jointUser.getAccounts().add(savedAccount);
                savedAccount.getUsers().add(jointUser);
            }
        }
        return toResponse(savedAccount);
    }

    @Transactional
    public AccountResponse approveAccount(AlterAccountRequest request) {
        return changePendingStatus(request, AccountStatusEnum.APPROVED);
    }

    @Transactional
    public AccountResponse denyAccount(AlterAccountRequest request) {
        return changePendingStatus(request, AccountStatusEnum.DENIED);
    }

    private AccountResponse changePendingStatus(AlterAccountRequest request, AccountStatusEnum newStatus) {
        AccountCredentials credentials = new AccountCredentials(request.getUsername(), request.getPassword());
        User user = userService.authenticate(credentials);
        // only allow admin and employee to do this
        if (user.getUserType() != UserTypeEnum.ADMIN && user.getUserType() != UserTypeEnum.EMPLOYEE) {
            throw new IllegalArgumentException("Not allowed for this role " + user.getUserType());            
        }
        // find the account
        Account account = accountRepository.findById(request.getAccountId())
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        // only pending accounts can be changed to approved or denied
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
