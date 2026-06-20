package org.example.http;

import com.sun.net.httpserver.Authenticator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;

public class JwtAuthenticator extends Authenticator {

    private static final String PREFIX = "Bearer ";
    private static final int UNAUTHORIZED = 401;

    private final JwtService jwt;

    public JwtAuthenticator(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    public Result authenticate(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith(PREFIX)) {
            return new Failure(UNAUTHORIZED);
        }
        try {
            String subject = jwt.verify(header.substring(PREFIX.length()));
            return new Success(new HttpPrincipal(subject, "products"));
        } catch (RuntimeException e) {
            return new Failure(UNAUTHORIZED);
        }
    }
}
