package org.example;

import org.example.db.Database;
import org.example.db.ProductService;
import org.example.domain.StoreService;
import org.example.http.HttpStoreServer;
import org.example.http.JwtService;
import org.example.http.Users;
import org.example.net.StoreServerTCP;
import org.example.net.StoreServerUDP;

public class Main {

    public static void main(String[] args) throws Exception {
        Database database = Database.inMemory("store");
        database.initSchema();
        ProductService products = new ProductService(database);

        StoreServerTCP tcp = new StoreServerTCP(5000, new StoreService(products));
        tcp.start();

        StoreServerUDP udp = new StoreServerUDP(5001, new StoreService(products));
        udp.start();

        Users users = new Users();
        users.add("admin", "admin");
        HttpStoreServer http = new HttpStoreServer(8080, products, new JwtService("change-me"), users);
        http.start();

        System.out.println("TCP " + tcp.port() + ", UDP " + udp.port() + ", HTTP " + http.port());
    }
}
