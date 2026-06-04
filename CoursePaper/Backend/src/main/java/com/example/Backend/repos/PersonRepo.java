package com.example.Backend.repos;

import com.example.Backend.entities.Person;
import org.springframework.data.repository.CrudRepository;

public interface PersonRepo extends CrudRepository<Person, Long> {
}
