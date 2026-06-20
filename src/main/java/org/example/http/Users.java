package org.example.http;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Users {

    private final Map<String, String> credentials = new ConcurrentHashMap<>();

    public void add(String login, String password) {
        credentials.put(login, password);
    }

    public boolean authenticate(String login, String password) {
        return login != null && password != null && password.equals(credentials.get(login));
    }
}
