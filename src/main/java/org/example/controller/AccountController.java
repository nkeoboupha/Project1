package org.example.controller;

import org.example.service.AccountService;
import org.example.controller.dto.AccountCredentials;
import org.example.controller.dto.DebitOrCreditRequest;
import org.example.controller.dto.TransferRequest;
import org.example.controller.dto.AccountResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.example.controller.dto.ApplicationRequest;
import org.example.controller.dto.AlterAccountRequest;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {
    private final AccountService accountService;

    public AccountController(AccountService accountService){
        this.accountService = accountService;
    }
    @PostMapping()
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody ApplicationRequest ar){
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.applyForAccount(ar));
    }
    @PostMapping("/{id}/approvals")
    public ResponseEntity<AccountResponse> approveAccount(@Valid @RequestBody AlterAccountRequest aac, @PathVariable Integer id){
        return ResponseEntity.status(HttpStatus.OK).body(accountService.approveAccount(aac, id));
    }
    @PostMapping("/{id}/denials")
    public ResponseEntity<AccountResponse> denyAccount(@Valid @RequestBody AlterAccountRequest aac, @PathVariable Integer id){
        return ResponseEntity.status(HttpStatus.OK).body(accountService.denyAccount(aac, id));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<AccountResponse> deleteAccount(@Valid @RequestBody AccountCredentials ac, @PathVariable Integer id){
        return ResponseEntity.status(HttpStatus.OK).body(accountService.cancelAccount(ac, id));
    }
    @PostMapping("/{id}/withdrawals")
    public ResponseEntity<AccountResponse> withdrawFromAccount(@Valid @RequestBody DebitOrCreditRequest debitRequest, @PathVariable Integer id){
        return ResponseEntity.status(HttpStatus.OK).body(accountService.withdraw(debitRequest, id));
    }
    @PostMapping("/{id}/deposits")
    public ResponseEntity<AccountResponse> depositToAccount(@Valid @RequestBody DebitOrCreditRequest creditRequest, @PathVariable Integer id){
        return ResponseEntity.status(HttpStatus.OK).body(accountService.deposit(creditRequest, id));
    }
    @PostMapping("/{id}/tranfsers")
    public ResponseEntity<AccountResponse> transferFromAccount(@Valid @RequestBody TransferRequest transferRequest, @PathVariable Integer id){
        return ResponseEntity.status(HttpStatus.OK).body(accountService.transfer(transferRequest, id));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public String handleBadData(IllegalArgumentException iae){
        return iae.getMessage();
    }

}
