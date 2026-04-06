package com.smartbalance.auth.dto;

import java.util.List;

public record UserInfoResponse(
    String sub, String preferredUsername, String email, List<String> roles) {}
