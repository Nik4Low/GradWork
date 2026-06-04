package com.example.Backend.repos;

import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

import com.example.Backend.entities.AppUser;

public interface AppUserRepo extends CrudRepository<AppUser, String> {
    Optional<AppUser> findByUsername(String username);
}
