package com.jian.community.util;

import com.jian.community.domain.model.User;

public class TestFixtures {

    public static User getUser() {
        return User.of(
                "example@gmail.com",
                "sdkgjqp3g2fff",
                "예시",
                "http://localhost:8080/files/images/img.png"
        );
    }

    public static User getUser(String email, String password) {
        return User.of(
                email,
                password,
                "예시",
                "http://localhost:8080/files/images/img.png"
        );
    }
}
