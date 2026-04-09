package com.financeassistant.household.identity;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.household.identity.dto.ChildProfileResponse;
import com.financeassistant.household.identity.dto.CreateChildProfileRequest;
import com.financeassistant.household.identity.dto.UpdateChildProfileRequest;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChildProfileServiceTest {

    @Mock private ChildProfileRepository childProfileRepository;
    @Mock private HouseholdRepository householdRepository;

    @InjectMocks
    private ChildProfileService childProfileService;

    private Household stubHousehold(UUID householdId) {
        Household h = Household.builder().name("Smith Family").inviteCode("ABCD1234").build();
        when(householdRepository.findById(householdId)).thenReturn(Optional.of(h));
        return h;
    }

    @Test
    void create_savesChildProfile() {
        UUID householdId = UUID.randomUUID();
        Household household = stubHousehold(householdId);
        when(childProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ChildProfileResponse response = childProfileService.create(householdId,
                new CreateChildProfileRequest("Emma", LocalDate.of(2018, 5, 10), null));

        assertEquals("Emma", response.name());
        assertEquals(LocalDate.of(2018, 5, 10), response.birthDate());
        assertEquals(0, response.pointsBalance());
    }

    @Test
    void create_householdNotFound_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        when(householdRepository.findById(householdId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> childProfileService.create(householdId,
                        new CreateChildProfileRequest("Emma", null, null)));
    }

    @Test
    void list_returnsAllChildrenForHousehold() {
        UUID householdId = UUID.randomUUID();
        Household household = Household.builder().name("Smith Family").inviteCode("ABCD1234").build();
        ChildProfile child1 = ChildProfile.builder().household(household).name("Emma").build();
        ChildProfile child2 = ChildProfile.builder().household(household).name("Jack").build();

        when(childProfileRepository.findByHousehold_Id(householdId)).thenReturn(List.of(child1, child2));

        List<ChildProfileResponse> result = childProfileService.list(householdId);

        assertEquals(2, result.size());
        assertEquals("Emma", result.get(0).name());
        assertEquals("Jack", result.get(1).name());
    }

    @Test
    void update_modifiesNameAndBirthDate() {
        UUID householdId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        Household household = Household.builder().name("Smith Family").inviteCode("ABCD1234").build();
        ChildProfile child = ChildProfile.builder().household(household).name("Emma").build();

        when(childProfileRepository.findByIdAndHousehold_Id(childId, householdId))
                .thenReturn(Optional.of(child));
        when(childProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ChildProfileResponse response = childProfileService.update(householdId, childId,
                new UpdateChildProfileRequest("Emmy", LocalDate.of(2018, 5, 10), null));

        assertEquals("Emmy", response.name());
        assertEquals(LocalDate.of(2018, 5, 10), response.birthDate());
    }

    @Test
    void update_childNotFound_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        when(childProfileRepository.findByIdAndHousehold_Id(childId, householdId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> childProfileService.update(householdId, childId,
                        new UpdateChildProfileRequest("Emmy", null, null)));
    }

    @Test
    void delete_removesChildProfile() {
        UUID householdId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        Household household = Household.builder().name("Smith Family").inviteCode("ABCD1234").build();
        ChildProfile child = ChildProfile.builder().household(household).name("Emma").build();

        when(childProfileRepository.findByIdAndHousehold_Id(childId, householdId))
                .thenReturn(Optional.of(child));

        childProfileService.delete(householdId, childId);

        verify(childProfileRepository).delete(child);
    }

    @Test
    void delete_childNotFound_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        when(childProfileRepository.findByIdAndHousehold_Id(childId, householdId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> childProfileService.delete(householdId, childId));
    }
}
