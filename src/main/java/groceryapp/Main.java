package groceryapp;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.awt.Desktop;
import java.io.InputStream;

public class Main {

    public static void main(String[] args) throws Exception {

        // Create a local web server
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 8080), 0
        );

        // Serve the HTML page
        server.createContext("/", exchange -> {

            try (InputStream stream =
                         Main.class.getResourceAsStream("/web/index.html")) {

                byte[] response = stream.readAllBytes();

                exchange.getResponseHeaders().set(
                        "Content-Type", "text/html; charset=UTF-8"
                );

                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);

            } finally {
                exchange.close();
            }
        });

        // Serve the JavaScript file
        server.createContext("/script.js", exchange -> {

            try (InputStream stream =
                         Main.class.getResourceAsStream("/web/script.js")) {

                byte[] response = stream.readAllBytes();

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/javascript; charset=UTF-8"
                );

                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);

            } finally {
                exchange.close();
            }
        });

        // Handle recipe requests from JavaScript
        server.createContext("/api/recipe", exchange -> {

            // Retrieve the query from the URL
            String query = exchange.getRequestURI().getQuery();

            // Extract the recipe ID
            String recipeID = query.split("=", 2)[1];

            // Execute java function
            String response = processRecipe(recipeID);

            byte[] responseBytes = response.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
            );

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, responseBytes.length);
            exchange.getResponseBody().write(responseBytes);
            exchange.close();
        });

        // Serve the CSS file
        server.createContext("/style.css", exchange -> {

            try (InputStream stream =
                         Main.class.getResourceAsStream("/web/style.css")) {

                byte[] response = stream.readAllBytes();

                exchange.getResponseHeaders().set(
                        "Content-Type", "text/css; charset=UTF-8"
                );

                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);

            } finally {
                exchange.close();
            }
        });

        // Start the server
        server.start();

        // Launch the website in the browser
        Desktop.getDesktop().browse(
                new URI("http://localhost:8080")
        );
    }

    public static String processRecipe(String recipeID) {

        System.out.println("Selected recipe: " + recipeID);

        String tempString = """
        [
            {
                "name": "Spaghetti Pasta",
                "price": 1.49,
                "location": "Ralphs"
            },
            {
                "name": "Ground Beef",
                "price": 5.49,
                "location": "Ralphs"
            },
            {
                "name": "Tomato Sauce",
                "price": 1.79,
                "location": "Ralphs"
            }
        ]
        """;

        // Temporary grocery data for testing
        return tempString;
    }
}