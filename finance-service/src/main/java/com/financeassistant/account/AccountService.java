package com.financeassistant.account;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.account.dto.AccountResponse;
import com.financeassistant.account.dto.CreateAccountRequest;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public List<AccountResponse> listAccounts(UUID householdId) {
        return accountRepository.findByHouseholdIdOrderByCreatedAtAsc(householdId)
                .stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional
    public AccountResponse createAccount(UUID userId, UUID householdId, CreateAccountRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Account account = Account.builder()
                .user(user)
                .householdId(householdId)
                .name(request.name())
                .type(request.type())
                .initialBalance(request.initialBalance() != null ? request.initialBalance() : java.math.BigDecimal.ZERO)
                .build();

        return AccountResponse.from(accountRepository.save(account));
    }

    @Transactional
    public void deleteAccount(UUID householdId, UUID accountId) {
        if (!accountRepository.existsByIdAndHouseholdId(accountId, householdId)) {
            throw new ResourceNotFoundException("Account not found");
        }
        accountRepository.deleteById(accountId);
    }
}
