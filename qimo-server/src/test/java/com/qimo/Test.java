package com.qimo;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;


@SpringBootTest
public class Test {
    public static void main(String[] args) {
        System.out.println(new BCryptPasswordEncoder(10).encode("123456"));
    }
}
