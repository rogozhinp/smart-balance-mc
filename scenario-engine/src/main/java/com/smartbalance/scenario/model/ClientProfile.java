package com.smartbalance.scenario.model;

import java.time.LocalDateTime;

public record ClientProfile(
    Long id, String username, String email, String phone, Long branchId, LocalDateTime createdAt) {}
