package com.financeassistant.account;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.account.dto.AccountResponse;
import com.financeassistant.account.dto.CreateAccountRequest;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock AccountRepository accountRepository;
    @Mock UserRepository userRepository;
    @InjectMocks AccountService accountService;

    @Test
    void listAccounts_returnsHouseholdAccounts() {
        UUID householdId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("a@b.com").build();
        Account account = Account.builder()
                .id(UUID.randomUUID()).user(user).householdId(householdId).name("Wallet")
                .type(AccountType.CASH).initialBalance(BigDecimal.ZERO).currency("VND").build();

        when(accountRepository.findByHouseholdIdOrderByCreatedAtAsc(householdId)).thenReturn(List.of(account));

        List<AccountResponse> result = accountService.listAccounts(householdId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Wallet");
    }

    @Test
    void createAccount_savesAndReturnsResponse() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();
        User user = User.builder().id(userId).email("a@b.com").build();
        CreateAccountRequest request = new CreateAccountRequest("Savings", AccountType.SAVINGS, BigDecimal.valueOf(1_000_000));

        Account saved = Account.builder()
                .id(UUID.randomUUID()).user(user).householdId(householdId).name("Savings")
                .type(AccountType.SAVINGS).initialBalance(BigDecimal.valueOf(1_000_000)).currency("VND").build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(accountRepository.save(any())).thenReturn(saved);

        AccountResponse response = accountService.createAccount(userId, householdId, request);

        assertThat(response.name()).isEqualTo("Savings");
        assertThat(response.type()).isEqualTo(AccountType.SAVINGS);
        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void createAccount_userNotFound_throwsResourceNotFoundException() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.createAccount(userId, householdId,
                new CreateAccountRequest("X", AccountType.CASH, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteAccount_notInHousehold_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(accountRepository.existsByIdAndHouseholdId(accountId, householdId)).thenReturn(false);

        assertThatThrownBy(() -> accountService.deleteAccount(householdId, accountId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteAccount_inHousehold_deletesSuccessfully() {
        UUID householdId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(accountRepository.existsByIdAndHouseholdId(accountId, householdId)).thenReturn(true);

        accountService.deleteAccount(householdId, accountId);

        verify(accountRepository).deleteById(accountId);
    }
}
