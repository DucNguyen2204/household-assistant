package com.financeassistant.user.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record UpdateUserHouseholdRequest(@NotNull UUID householdId) {}
