package com.financeassistant.household.identity;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.household.client.FinanceServiceClient;
import com.financeassistant.household.identity.dto.CreateHouseholdRequest;
import com.financeassistant.household.identity.dto.HouseholdResponse;
import com.financeassistant.household.shared.exception.DuplicateResourceException;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HouseholdServiceTest {

    @Mock private HouseholdRepository householdRepository;
    @Mock private HouseholdMemberRepository memberRepository;
    @Mock private FinanceServiceClient financeServiceClient;

    @InjectMocks
    private HouseholdService householdService;

    @Test
    void create_savesHouseholdAndMember_notifiesFinanceService() {
        UUID userId = UUID.randomUUID();
        when(memberRepository.existsByUserId(userId)).thenReturn(false);
        when(householdRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        HouseholdResponse response = householdService.create(userId, "Alice", new CreateHouseholdRequest("Smith Family"));

        assertEquals("Smith Family", response.name());
        assertNotNull(response.inviteCode());
        assertEquals(8, response.inviteCode().length());

        ArgumentCaptor<UUID> householdIdCaptor = ArgumentCaptor.forClass(UUID.class);
        verify(financeServiceClient).updateUserHousehold(any(), householdIdCaptor.capture());
    }

    @Test
    void create_whenUserAlreadyInHousehold_throwsDuplicateResourceException() {
        UUID userId = UUID.randomUUID();
        when(memberRepository.existsByUserId(userId)).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> householdService.create(userId, "Alice", new CreateHouseholdRequest("Smith Family")));

        verify(householdRepository, never()).save(any());
        verify(financeServiceClient, never()).updateUserHousehold(any(), any());
    }

    @Test
    void join_savesNewMember_notifiesFinanceService() {
        UUID userId = UUID.randomUUID();
        Household household = Household.builder().name("Smith Family").inviteCode("ABCD1234").build();

        when(memberRepository.existsByUserId(userId)).thenReturn(false);
        when(householdRepository.findByInviteCode("ABCD1234")).thenReturn(Optional.of(household));
        when(memberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        HouseholdResponse response = householdService.join(userId, "Bob", "ABCD1234");

        assertEquals("Smith Family", response.name());
        verify(financeServiceClient).updateUserHousehold(any(), any());
    }

    @Test
    void join_invalidCode_throwsResourceNotFoundException() {
        UUID userId = UUID.randomUUID();
        when(memberRepository.existsByUserId(userId)).thenReturn(false);
        when(householdRepository.findByInviteCode("BADCODE")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> householdService.join(userId, "Bob", "BADCODE"));

        verify(financeServiceClient, never()).updateUserHousehold(any(), any());
    }

    @Test
    void join_whenUserAlreadyInHousehold_throwsDuplicateResourceException() {
        UUID userId = UUID.randomUUID();
        when(memberRepository.existsByUserId(userId)).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> householdService.join(userId, "Bob", "ABCD1234"));

        verify(financeServiceClient, never()).updateUserHousehold(any(), any());
    }

    @Test
    void get_returnsHouseholdResponse() {
        UUID householdId = UUID.randomUUID();
        Household household = Household.builder().name("Smith Family").inviteCode("ABCD1234").build();

        when(householdRepository.findById(householdId)).thenReturn(Optional.of(household));

        HouseholdResponse response = householdService.get(householdId);

        assertEquals("Smith Family", response.name());
    }

    @Test
    void get_notFound_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        when(householdRepository.findById(householdId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> householdService.get(householdId));
    }

    @Test
    void refreshInviteCode_generatesNewCode() {
        UUID householdId = UUID.randomUUID();
        Household household = Household.builder().name("Smith Family").inviteCode("OLDCODE").build();

        when(householdRepository.findById(householdId)).thenReturn(Optional.of(household));
        when(householdRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String newCode = householdService.refreshInviteCode(householdId);

        assertNotNull(newCode);
        assertEquals(8, newCode.length());
    }
}
