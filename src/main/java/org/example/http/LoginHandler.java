package org.example.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;

public class LoginHandler implements HttpHandler {

    private final Users users;
    private final JwtService jwt;

    public LoginHandler(Users users, JwtService jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            Json.status(exchange, 405);
            return;
        }
        try {
            LoginRequest request = Json.parse(exchange.getRequestBody(), LoginRequest.class);
            if (request != null && users.authenticate(request.login, request.password)) {
                Json.write(exchange, 200, new TokenResponse(jwt.issue(request.login)));
            } else {
                Json.status(exchange, 401);
            }
        } catch (RuntimeException e) {
            Json.status(exchange, 400);
        }
    }
}
