package com.qimo.tool;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class GenerateBcryptHash {

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);
        String rawPassword = "我的密码";
        String hash = encoder.encode(rawPassword);

        System.out.println("password_hash: " + hash);
        System.out.println("verify: " + encoder.matches(rawPassword, hash));
    }
}
