package com.tini3d.module.auth.service;

import com.tini3d.module.auth.dto.*;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse adminLogin(AdminLoginRequest request);
    AuthResponse refresh(String refreshToken);
    void logout(String refreshToken);
}
