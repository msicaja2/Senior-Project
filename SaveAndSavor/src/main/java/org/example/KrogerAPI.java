package org.example;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;


import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;


public class KrogerAPI {

    private static final String BASE = "https://api.kroger.com/v1/";
    private final HttpClient http = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    private final String clientId;
    private final String clientSecret;

    public KrogerAPI(String clientId, String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }



    static class TokenResponse {
        @SerializedName("access_token") String accessToken;
        @SerializedName("expires_in") int expiresIn;
    }

    static class ProductResponse { List<Product> data; }
    static class Product { String productId; String description; String brand; List<Item> items; }
    static class Item { Price price; }
    static class Price { double regular; double promo; }

    public String getToken() throws Exception {
        String creds = Base64.getEncoder()
                .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

        HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + "connect/oauth2/token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Authorization", "Basic " + creds)
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials&scope=product.compact"))
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new RuntimeException("Token error " + res.statusCode() + ": " + res.body());
        }
        return gson.fromJson(res.body(), TokenResponse.class).accessToken;
    }

    private static String csv(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }



    public static void exportCsv(List<Product> products, String filename) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(Path.of(filename)))) {
            out.println("product_id,brand,description,regular_price,promo_price");
            for (Product p : products) {
                double regular = 0, promo = 0;
                if (p.items != null && !p.items.isEmpty() && p.items.get(0).price != null) {
                    regular = p.items.get(0).price.regular;
                    promo = p.items.get(0).price.promo;
                }
                out.println(csv(p.productId) + "," + csv(p.brand) + "," + csv(p.description)
                        + "," + regular + "," + promo);
            }
        }
    }

    public ProductResponse searchProducts(String token, String term, String locationId, int limit) throws Exception {
        StringBuilder url = new StringBuilder(BASE + "products?filter.term=")
                .append(URLEncoder.encode(term, StandardCharsets.UTF_8))
                .append("&filter.limit=").append(limit);
        if (locationId != null && !locationId.isBlank()) {
            url.append("&filter.locationId=").append(locationId);
        }

        HttpRequest req = HttpRequest.newBuilder(URI.create(url.toString()))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new RuntimeException("Search error " + res.statusCode() + ": " + res.body());
        }
        return gson.fromJson(res.body(), ProductResponse.class);
    }

    public static void main(String[] args) throws Exception {
        KrogerAPI client = new KrogerAPI(
                System.getenv("KROGER_CLIENT_ID"),
                System.getenv("KROGER_CLIENT_SECRET"));




        String token = client.getToken();
        ProductResponse result = client.searchProducts(token, "milk", System.getenv("KROGER_LOCATION_ID"), 50);
        //exportCsv(result.data, "products.csv");
        System.out.println("Wrote " + result.data.size() + " products");


      /*  for (Product p : result.data) {
            double price = (p.items != null && !p.items.isEmpty() && p.items.get(0).price != null)
                    ? p.items.get(0).price.regular : 0;
            System.out.println(p.brand + " - " + p.description + " ($" + price + ")");
        } */
    }
}