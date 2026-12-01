package org.example.repository.entity;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

@Entity
@Table(name="account")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatusEnum status;

    @ManyToMany(mappedBy="accounts")
    private Set<User> users = new HashSet<>();

    @Column(nullable = false)
    private BigDecimal balance = BigDecimal.ZERO;

    public Account(){}

    public Account(Integer accountId, AccountStatusEnum status){
        this.accountId = accountId;
        this.status = status;
    }

    public Integer getAccountId(){
        return accountId;
    }
    public void setAccountId(Integer accountId){
        this.accountId = accountId;
    }
    public AccountStatusEnum getStatus(){
        return status;
    }
    public void setStatus(AccountStatusEnum status){
        this.status = status;
    }
    public Set<User> getUsers(){
        return users;
    }
    public void setUsers(Set<User> users){
        this.users = users;
    }

    public BigDecimal getBalance() {
        return balance;
    }
    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
}
