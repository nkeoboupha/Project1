package org.example.controller;

import org.example.repository.entity.User;
import org.example.service.UserService;
import org.example.service.AccountService;
import org.example.controller.dto.AccountCredentials;
import org.example.controller.dto.DebitOrCreditRequest;
import org.example.controller.dto.TransferRequest;
import org.example.controller.dto.AccountResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.Optional;
import java.util.List;
import org.example.controller.dto.ApplicationRequest;
import org.example.controller.dto.AlterAccountRequest;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {
    private final AccountService accountService;
    private final UserService userService;

    public AccountController(AccountService accountService, UserService userService){
        this.accountService = accountService;
        this.userService = userService;
    }
    @GetMapping()
    public ResponseEntity<List<AccountResponse>> getAccounts(){
        return(ResponseEntity.status(200).body(accountService.getAccounts()));
    }
    @PostMapping()
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody ApplicationRequest ar){
        AccountResponse newAccount = accountService.applyForAccount(ar);
        if(newAccount != null){
            return ResponseEntity.status(200).body(newAccount);
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    @PostMapping("/{id}/approvals")
    public ResponseEntity<Void> approveAccount(@Valid @RequestBody AlterAccountRequest aac){
        String outcome = accountService.approveAccount(aac);
        switch(outcome){
            case "approved":
                return ResponseEntity.status(200).build();
            case "unauthorized":
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            case "no pending account":
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).build();
            default:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    @PostMapping("/{id}/denials")
    public ResponseEntity<Void> denyAccount(@Valid @RequestBody AlterAccountRequest aac){
        String outcome = accountService.denyAccount(aac);
        switch(outcome){
            case "denied":
                return ResponseEntity.status(200).build();
            case "unauthorized":
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            case "no pending account":
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).build();
            default:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAccount(@Valid @RequestBody AccountCredentials ac, @PathVariable Integer id){
        String outcome = accountService.cancelAccount(ac, id);
        switch(outcome){
            case "deleted":
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            case "unauthorized":
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            default:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    @PostMapping("/{id}/withdrawals")
    public ResponseEntity<Void> withdrawFromAccount(@Valid @RequestBody DebitOrCreditRequest debitRequest, @PathVariable Integer id){
        AccountCredentials ac = new AccountCredentials(debitRequest.getUsername(), debitRequest.getPassword());
        String outcome = accountService.processWithdrawal(ac, id);
        switch(outcome){
            case "accepted":
                return ResponseEntity.status(HttpStatus.ACCEPTED).build();
            case "unauthorized":
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            case "negative value":
            case "amount exceeds balance":
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).build();
            default:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    @PostMapping("/{id}/deposits")
    public ResponseEntity<Void> depositToAccount(@Valid @RequestBody DebitOrCreditRequest creditRequest, @PathVariable Integer id){
        String outcome = accountService.processDeposit(creditRequest, id);
        switch(outcome){
            case "accepted":
                return ResponseEntity.status(HttpStatus.ACCEPTED).build();
            case "unauthorized":
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            case "negative value":
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).build();
            default:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    @PostMapping("/{id}/tranfsers")
    public ResponseEntity<Void> transferFromAccount(@Valid @RequestBody TransferRequest transferRequest, @PathVariable Integer id){
        String outcome = accountService.processTransfer(transferRequest, id);
        switch(outcome){
            case "accepted":
                return ResponseEntity.status(HttpStatus.ACCEPTED).build();
            case "unauthorized":
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            case "negative value":
            case "amount exceeds balance":
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).build();
            default:
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

}
