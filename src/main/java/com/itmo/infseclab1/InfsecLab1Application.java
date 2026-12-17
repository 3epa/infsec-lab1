package com.itmo.infseclab1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class InfsecLab1Application {

    public static void main(String[] args) {
        SpringApplication.run(InfsecLab1Application.class, args);
    }

}
