package com.goodee.b2b.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UserSessionIndex {

    private final Map<String, Object> principalByEmail = new ConcurrentHashMap<>();

    public void put(String email, Object principal){
        principalByEmail.put(email, principal);
    }

    public Object getPrincipal(String email) {
        return principalByEmail.get(email);
    }

    public void remove(String email) {
        principalByEmail.remove(email);
    }


}
