package com.example.Backend.services;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.example.Backend.dto.LoginRequest;
import com.example.Backend.dto.LoginResponse;
import com.example.Backend.dto.UserProfileDto;
import com.example.Backend.entities.AppUser;
import com.example.Backend.repos.AppUserRepo;
import com.example.Backend.security.JwtService;

@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final AppUserRepo appUserRepo;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager,
                       AppUserRepo appUserRepo,
                       JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.appUserRepo = appUserRepo;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (Exception ex) {
            throw new BadCredentialsException("Invalid username or password");
        }

        UserDetails principal = (UserDetails) auth.getPrincipal();
        AppUser user = appUserRepo.findByUsername(principal.getUsername())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        String token = jwtService.generateToken(principal);
        return new LoginResponse(token, user.getUsername(), user.getDisplayName(), user.getRole());
    }

    public UserProfileDto profileByUsername(String username) {
        AppUser user = appUserRepo.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        return new UserProfileDto(user.getUsername(), user.getDisplayName(), user.getRole());
    }
}
