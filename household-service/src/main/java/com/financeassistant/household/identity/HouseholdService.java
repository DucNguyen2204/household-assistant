package com.financeassistant.household.identity;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.household.client.FinanceServiceClient;
import com.financeassistant.household.identity.dto.CreateHouseholdRequest;
import com.financeassistant.household.identity.dto.HouseholdResponse;
import com.financeassistant.household.identity.dto.MemberResponse;
import com.financeassistant.household.shared.exception.DuplicateResourceException;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

@Service
@RequiredArgsConstructor
public class HouseholdService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final FinanceServiceClient financeServiceClient;

    @Transactional
    public HouseholdResponse create(UUID userId, String displayName, CreateHouseholdRequest request) {
        if (memberRepository.existsByUserId(userId)) {
            throw new DuplicateResourceException("User already belongs to a household");
        }

        Household household = Household.builder()
                .name(request.name())
                .inviteCode(generateInviteCode())
                .build();
        householdRepository.save(household);

        HouseholdMember member = HouseholdMember.builder()
                .household(household)
                .userId(userId)
                .displayName(displayName)
                .build();
        memberRepository.save(member);
        household.getMembers().add(member);

        financeServiceClient.updateUserHousehold(userId, household.getId());

        return HouseholdResponse.from(household);
    }

    @Transactional(readOnly = true)
    public HouseholdResponse get(UUID householdId) {
        Household household = householdRepository.findById(householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Household not found"));
        return HouseholdResponse.from(household);
    }

    @Transactional
    public HouseholdResponse join(UUID userId, String displayName, String inviteCode) {
        if (memberRepository.existsByUserId(userId)) {
            throw new DuplicateResourceException("User already belongs to a household");
        }

        Household household = householdRepository.findByInviteCode(inviteCode.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid invite code"));

        HouseholdMember member = HouseholdMember.builder()
                .household(household)
                .userId(userId)
                .displayName(displayName)
                .build();
        memberRepository.save(member);
        household.getMembers().add(member);

        financeServiceClient.updateUserHousehold(userId, household.getId());

        return HouseholdResponse.from(household);
    }

    @Transactional
    public String refreshInviteCode(UUID householdId) {
        Household household = householdRepository.findById(householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Household not found"));
        household.setInviteCode(generateInviteCode());
        householdRepository.save(household);
        return household.getInviteCode();
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(UUID householdId) {
        return memberRepository.findByHousehold_Id(householdId).stream()
                .map(MemberResponse::from)
                .toList();
    }

    private String generateInviteCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
