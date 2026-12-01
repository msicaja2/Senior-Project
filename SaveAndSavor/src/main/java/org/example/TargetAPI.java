package org.example;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class TargetAPI {
    private static final String BASE = "https://api.redcircleapi.com/request";
    private final HttpClient http = HttpClient.newHttpClient();
    private final String apiKey;

    public TargetAPI(String apiKey) {
        this.apiKey = apiKey;
    }

    private static String unescape(String s) {
        if (s == null) return "";
        Matcher m = Pattern.compile("&#(\\d+);").matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String ch = String.valueOf((char) Integer.parseInt(m.group(1)));
            m.appendReplacement(sb, Matcher.quoteReplacement(ch));
        }
        m.appendTail(sb);
        return sb.toString()
                .replace("&amp;", "&").replace("&quot;", "\"")
                .replace("&lt;", "<").replace("&gt;", ">");
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    /*
    // Equivalent of requests.get(url, params) in your Python code
    public String searchRaw(String term, String categoryId) throws Exception {
        StringBuilder url = new StringBuilder(BASE)
                .append("?api_key=").append(enc(apiKey))
                .append("&type=search")
                .append("&search_term=").append(enc(term));
        if (categoryId != null && !categoryId.isBlank()) {
            url.append("&category_id=").append(enc(categoryId));
        }

        HttpRequest req = HttpRequest.newBuilder(URI.create(url.toString()))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new RuntimeException("RedCircle error " + res.statusCode() + ": " + res.body());
        }
        return res.body();
    }
    
     */
    
    public static class Row {
        public String source, id, brand, name, price, link;
    }

    private static String str(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) return "";
        return o.get(key).getAsString();
    }

    private static JsonObject obj(JsonObject o, String key) {
        if (o == null || !o.has(key) || !o.get(key).isJsonObject()) return null;
        return o.getAsJsonObject(key);
    }

    private static String csv(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    public static void saveCsv(List<Row> rows, String filename) throws java.io.IOException {
        try (java.io.PrintWriter out = new java.io.PrintWriter(
                Files.newBufferedWriter(Path.of(filename), StandardCharsets.UTF_8))) {
            out.println("source,id,brand,name,price,link");
            for (Row r : rows) {
                out.println(csv(r.source) + "," + csv(r.id) + "," + csv(r.brand) + ","
                        + csv(r.name) + "," + csv(r.price) + "," + csv(r.link));
            }
        }
    }

    public String request(Map<String, String> params) throws Exception {
        StringBuilder url = new StringBuilder(BASE).append("?api_key=").append(enc(apiKey));
        for (Map.Entry<String, String> e : params.entrySet()) {
            url.append("&").append(enc(e.getKey())).append("=").append(enc(e.getValue()));
        }

        HttpRequest req = HttpRequest.newBuilder(URI.create(url.toString()))
                .timeout(java.time.Duration.ofSeconds(60))
                .header("Accept", "application/json")
                .GET()
                .build();

        int maxAttempts = 3;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            int code = res.statusCode();
            if (code == 200) return res.body();

            boolean retryable = code >= 500 || code == 429;
            if (!retryable || attempt == maxAttempts) {
                throw new RuntimeException("RedCircle error " + code + ": " + res.body());
            }
            Thread.sleep(3000L * attempt);
        }
        throw new IllegalStateException("unreachable");
    }

    /*
    public List<Row> search(String term, String categoryId) throws Exception {
        String body = searchRaw(term, categoryId);
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        List<Row> rows = new ArrayList<>();

        if (!root.has("search_results") || !root.get("search_results").isJsonArray()) return rows;
        JsonArray results = root.getAsJsonArray("search_results");

        for (JsonElement e : results) {
            JsonObject r = e.getAsJsonObject();
            JsonObject product = obj(r, "product");
            JsonObject primary = obj(obj(r, "offers"), "primary");

            Row row = new Row();
            row.source = "Target";
            row.id = str(product, "tcin");
            row.brand = str(product, "brand");
            row.name = str(product, "title");
            row.link = str(product, "link");
            row.price = str(primary, "price");
            rows.add(row);
        }
        return rows;
    }

     */
    private static void addRows(JsonArray results, Set<String> seen, List<Row> rows) {
        for (JsonElement e : results) {
            JsonObject r = e.getAsJsonObject();
            JsonObject product = obj(r, "product");
            JsonObject primary = obj(obj(r, "offers"), "primary");

            String tcin = str(product, "tcin");
            if (!seen.add(tcin)) continue; // skip duplicates

            String price = str(primary, "price");
            if (price.isEmpty()) price = str(primary, "min_price");
            if (price.isEmpty()) price = str(primary, "regular_price");

            Row row = new Row();
            row.source = "Target";
            row.id = tcin;
            row.brand = unescape(str(product, "brand"));
            row.name = unescape(str(product, "title"));
            row.link = str(product, "link");
            row.price = price;
            rows.add(row);
        }
    }

     public String errorLogs() throws Exception {
        String url = "https://api.redcircleapi.com/errorlogs?api_key=" + enc(apiKey);

        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(java.time.Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new RuntimeException("Error logs request failed " + res.statusCode() + ": " + res.body());
        }
        return res.body();
    }



    // For a direct API response (category_results at the top level)
    public static List<Row> parseResponse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        List<Row> rows = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String key : new String[] {"category_results", "search_results"}) {
            if (root.has(key) && root.get(key).isJsonArray()) {
                addRows(root.getAsJsonArray(key), seen, rows);
            }
        }
        return rows;
    }

    public static void main(String[] args) throws Exception {
        TargetAPI t = new TargetAPI(System.getenv("REDCIRCLE_API_KEY"));

        try {
            Map<String, String> p = new java.util.LinkedHashMap<>();
            p.put("type", "search");
            //Currently only working zip code is 91325 Northridge
            p.put("customer_zipcode", "91325");
            //Put search term in here
            p.put("search_term", "peanut butter");
            //Catagory ID for Groceries: 5xt1a
            p.put("category_id", "5xt1a");
            String raw = t.request(p);
            List<Row> rows = parseResponse(raw);
            System.out.println("rows: " + rows.size());

            String filename = "peanutbutter.csv";
            saveCsv(rows, filename);
            System.out.println("Saved to: " + Path.of(filename).toAbsolutePath());
        } catch (Exception e) {
            System.out.println("search failed: " + e.getMessage());
        }

    }
}
