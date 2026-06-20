package org.example.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.example.db.ProductService;
import org.example.domain.Product;

import java.io.IOException;
import java.util.Optional;

public class ProductHandler implements HttpHandler {

    private final ProductService products;

    public ProductHandler(ProductService products) {
        this.products = products;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        try {
            if (path.equals("/products") || path.equals("/products/")) {
                if ("PUT".equals(method)) {
                    create(exchange);
                } else {
                    Json.status(exchange, 405);
                }
                return;
            }

            long id;
            try {
                id = parseId(path);
            } catch (NumberFormatException e) {
                Json.status(exchange, 400);
                return;
            }

            switch (method) {
                case "GET" -> get(exchange, id);
                case "POST" -> update(exchange, id);
                case "DELETE" -> delete(exchange, id);
                default -> Json.status(exchange, 405);
            }
        } catch (RuntimeException | IOException e) {
            Json.status(exchange, 500);
        }
    }

    private void create(HttpExchange exchange) throws IOException {
        Product product = Json.parse(exchange.getRequestBody(), Product.class);
        if (product == null || product.name == null || product.name.isBlank()) {
            Json.status(exchange, 400);
            return;
        }
        if (products.findByName(product.name).isPresent()) {
            Json.status(exchange, 409);
            return;
        }
        product.id = 0;
        Json.write(exchange, 201, products.create(product));
    }

    private void get(HttpExchange exchange, long id) throws IOException {
        Optional<Product> found = products.read(id);
        if (found.isPresent()) {
            Json.write(exchange, 200, found.get());
        } else {
            Json.status(exchange, 404);
        }
    }

    private void update(HttpExchange exchange, long id) throws IOException {
        if (products.read(id).isEmpty()) {
            Json.status(exchange, 404);
            return;
        }
        Product product = Json.parse(exchange.getRequestBody(), Product.class);
        if (product == null) {
            Json.status(exchange, 400);
            return;
        }
        product.id = id;
        products.update(product);
        Json.write(exchange, 200, product);
    }

    private void delete(HttpExchange exchange, long id) throws IOException {
        if (products.delete(id)) {
            Json.status(exchange, 204);
        } else {
            Json.status(exchange, 404);
        }
    }

    private static long parseId(String path) {
        String[] segments = path.split("/");
        return Long.parseLong(segments[segments.length - 1]);
    }
}
