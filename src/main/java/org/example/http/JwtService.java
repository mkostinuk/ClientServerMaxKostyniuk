package org.example.http;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;

import java.util.Date;

public class JwtService {

    private final Algorithm algorithm;
    private final JWTVerifier verifier;
    private final long ttlMillis;

    public JwtService(String secret) {
        this(secret, 3_600_000);
    }

    public JwtService(String secret, long ttlMillis) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.verifier = JWT.require(algorithm).build();
        this.ttlMillis = ttlMillis;
    }

    public String issue(String login) {
        long now = System.currentTimeMillis();
        return JWT.create()
                .withSubject(login)
                .withIssuedAt(new Date(now))
                .withExpiresAt(new Date(now + ttlMillis))
                .sign(algorithm);
    }

    public String verify(String token) {
        DecodedJWT decoded = verifier.verify(token);
        return decoded.getSubject();
    }
}
