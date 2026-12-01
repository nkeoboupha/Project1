package org.example.controller.dto;
import java.math.BigDecimal;
import java.util.List;

import org.example.repository.entity.AccountStatusEnum;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AccountResponse {
    private Integer accountId;
    private AccountStatusEnum status;
    private BigDecimal balance;
    private List<String> owners;
}
