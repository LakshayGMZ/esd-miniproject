package com.esd.project.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordEncoderConfig {

	@Bean
	PasswordEncoder passwordEncoder(@Value("${security.bcrypt.strength:10}") int strength) {
		return new BCryptPasswordEncoder(strength);
	}
}
