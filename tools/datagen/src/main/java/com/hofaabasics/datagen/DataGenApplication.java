package com.hofaabasics.datagen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** java -jar datagen.jar --seed=42 --size=demo --tenant=hofaa --mode=dry-run */
@SpringBootApplication
public class DataGenApplication {
    public static void main(String[] args) {
        SpringApplication.run(DataGenApplication.class, args);
    }
}