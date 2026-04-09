package com.financeassistant.household.identity;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.household.identity.dto.ChildProfileResponse;
import com.financeassistant.household.identity.dto.CreateChildProfileRequest;
import com.financeassistant.household.identity.dto.UpdateChildProfileRequest;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

@Service
@RequiredArgsConstructor
public class ChildProfileService {

    private final ChildProfileRepository childProfileRepository;
    private final HouseholdRepository householdRepository;

    @Transactional
    public ChildProfileResponse create(UUID householdId, CreateChildProfileRequest request) {
        Household household = householdRepository.findById(householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Household not found"));

        ChildProfile child = ChildProfile.builder()
                .household(household)
                .name(request.name())
                .birthDate(request.birthDate())
                .avatarUrl(request.avatarUrl())
                .build();

        childProfileRepository.save(child);
        return ChildProfileResponse.from(child);
    }

    @Transactional(readOnly = true)
    public List<ChildProfileResponse> list(UUID householdId) {
        return childProfileRepository.findByHousehold_Id(householdId).stream()
                .map(ChildProfileResponse::from)
                .toList();
    }

    @Transactional
    public ChildProfileResponse update(UUID householdId, UUID childId, UpdateChildProfileRequest request) {
        ChildProfile child = childProfileRepository.findByIdAndHousehold_Id(childId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Child profile not found"));

        if (request.name() != null) child.setName(request.name());
        if (request.birthDate() != null) child.setBirthDate(request.birthDate());
        if (request.avatarUrl() != null) child.setAvatarUrl(request.avatarUrl());

        childProfileRepository.save(child);
        return ChildProfileResponse.from(child);
    }

    @Transactional
    public void delete(UUID householdId, UUID childId) {
        ChildProfile child = childProfileRepository.findByIdAndHousehold_Id(childId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Child profile not found"));
        childProfileRepository.delete(child);
    }
}
