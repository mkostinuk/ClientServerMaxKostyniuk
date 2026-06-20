package org.example.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.example.db.Database;
import org.example.db.ProductService;
import org.example.domain.Product;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class HttpApiTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private final Gson gson = new Gson();

    private HttpStoreServer server;
    private HttpClient client;
    private String baseUrl;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        Database database = Database.inMemory("http_test_" + SEQUENCE.incrementAndGet());
        database.initSchema();
        ProductService products = new ProductService(database);

        Users users = new Users();
        users.add("admin", "secret");

        server = new HttpStoreServer(0, products, new JwtService("test-secret"), users);
        server.start();

        baseUrl = "http://localhost:" + server.port();
        client = HttpClient.newHttpClient();
        token = login("admin", "secret");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/products/1")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void shouldRejectInvalidCredentials() throws Exception {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
                        .POST(BodyPublishers.ofString("{\"login\":\"admin\",\"password\":\"wrong\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void shouldCreateProductAndReadItBack() throws Exception {
        Product created = create(new Product("buckwheat", "cereal", 100, 5));
        assertThat(created.id).isPositive();

        HttpResponse<String> response = client.send(
                authorized("/products/" + created.id).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        Product fetched = gson.fromJson(response.body(), Product.class);
        assertThat(fetched.name).isEqualTo("buckwheat");
        assertThat(fetched.quantity).isEqualTo(100);
        assertThat(fetched.price).isEqualTo(5);
    }

    @Test
    void shouldRejectDuplicateName() throws Exception {
        create(new Product("rice", "cereal", 50, 10));

        HttpResponse<String> response = client.send(
                authorized("/products")
                        .PUT(BodyPublishers.ofString(gson.toJson(new Product("rice", "cereal", 1, 1))))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void shouldReturnNotFoundForUnknownProduct() throws Exception {
        HttpResponse<String> response = client.send(
                authorized("/products/9999").GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void shouldUpdateProduct() throws Exception {
        Product created = create(new Product("salt", "spice", 200, 1));
        created.quantity = 500;
        created.price = 9;

        HttpResponse<String> update = client.send(
                authorized("/products/" + created.id)
                        .POST(BodyPublishers.ofString(gson.toJson(created)))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(update.statusCode()).isEqualTo(200);

        HttpResponse<String> fetched = client.send(
                authorized("/products/" + created.id).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        Product product = gson.fromJson(fetched.body(), Product.class);
        assertThat(product.quantity).isEqualTo(500);
        assertThat(product.price).isEqualTo(9);
    }

    @Test
    void shouldDeleteProduct() throws Exception {
        Product created = create(new Product("sugar", "spice", 0, 20));

        HttpResponse<String> delete = client.send(
                authorized("/products/" + created.id).DELETE().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(delete.statusCode()).isEqualTo(204);

        HttpResponse<String> fetched = client.send(
                authorized("/products/" + created.id).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(fetched.statusCode()).isEqualTo(404);
    }

    private Product create(Product product) throws Exception {
        HttpResponse<String> response = client.send(
                authorized("/products")
                        .PUT(BodyPublishers.ofString(gson.toJson(product)))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(201);
        return gson.fromJson(response.body(), Product.class);
    }

    private HttpRequest.Builder authorized(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json");
    }

    private String login(String login, String password) throws Exception {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
                        .POST(BodyPublishers.ofString(
                                "{\"login\":\"" + login + "\",\"password\":\"" + password + "\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return gson.fromJson(response.body(), JsonObject.class).get("token").getAsString();
    }
}
