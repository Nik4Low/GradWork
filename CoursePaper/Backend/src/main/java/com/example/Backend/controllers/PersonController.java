package com.example.Backend.controllers;

import com.example.Backend.entities.Person;
import com.example.Backend.repos.PersonRepo;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.util.ResourceUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/person")
public class PersonController {

    private final static Logger logger = LoggerFactory.getLogger(PersonController.class);


    private final PersonRepo personRepo;

    public PersonController(PersonRepo personRepo) {
        this.personRepo = personRepo;
    }

    @PostMapping("/import")
    public void json() throws FileNotFoundException {
//        URL url = this.getClass().getClassLoader().getResource("MOCK_DATA.json");
//        if(url!=null){
            File jsonFile = ResourceUtils.getFile("classpath:MOCK_DATA.json");//new File(url.getFile());
            ObjectMapper mapper = new ObjectMapper();
            try {
                List<Person> people =  mapper.readValue(jsonFile, new TypeReference<List<Person>>() {});
                personRepo.saveAll(people);

                logger.info("All records saved");

            } catch (IOException e) {
                throw new RuntimeException(e);
            }
//        }else{
//            logger.info("No json file found");
//        }
    }
}
