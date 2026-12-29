package com.example.democlient;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * demo-client: a small web app that proves single sign-on.
 * It has no users and no passwords: it sends people to auth-server to log in, receives their tokens,
 * and calls the student API on their behalf with the access token.
 */
@SpringBootApplication
public class DemoClientApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoClientApplication.class, args);
    }
}
