package com.aquasense;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AquasenseApplication {

	public static void main(String[] args) {
		SpringApplication.run(AquasenseApplication.class, args);
	}

}
