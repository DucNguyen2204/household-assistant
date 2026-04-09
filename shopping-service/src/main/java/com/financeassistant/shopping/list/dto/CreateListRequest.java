package com.financeassistant.shopping.list.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateListRequest(@NotBlank String name) {}
