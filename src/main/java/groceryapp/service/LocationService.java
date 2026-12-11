package groceryapp.service;

import com.google.api.gax.core.NoCredentialsProvider;
import com.google.api.gax.rpc.FixedHeaderProvider;
import com.google.api.gax.rpc.HeaderProvider;
import com.google.maps.places.v1.*;
import com.google.type.LatLng;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.util.HashMap;
import java.util.Map;

public class LocationService {

    // API KEYS
    private final String googleApiKey = System.getenv("GOOGLE_MAPS_API_KEY");
    private final String geoApiKey = System.getenv("GEOAPIFY_API_KEY");


    private final String locationType = "grocery_store";

    // Other vars
    private final double radius = 5000.0;

    public LocationService() {

    }

    //// Purpose
    /// Takes a location as a string (could be zip code only or actual address) and returns an array of size 2
    /// containing the coordinates of the location given. The value at index 0 is the latitude and the value at
    /// index 1 is the longitude
    public double[] convertToLatLong(String location) {
        double[] latLong = new double[2];
        HttpClient client = HttpClient.newHttpClient();
        String url = "";

        if (isZipCode(location)) {
            url = "https://api.geoapify.com/v1/geocode/search"
                    + "?text=" + location
                    + "&type=postcode"
                    + "&filter=countrycode:us"
                    + "&apiKey=" + geoApiKey;
            System.out.println("Is a zipcode");
        }
        else {
            location = location.replaceAll(",", "%2C");
            location = location.replaceAll(" ", "%20");
            //System.out.println(location);
            url = "https://api.geoapify.com/v1/geocode/search"
                    + "?text=" + location
                    + "&format=json"
                    + "&apiKey=" + geoApiKey;
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            //System.out.println(response.body()); // Print out the result TEMP

            String body = response.body();

            //// Get the coords
            // Longitude
            int idx = body.indexOf("\"lat\"");
            latLong[0] = getCoord(idx, body);
            // Latitude
            idx = body.indexOf("\"lon\"");
            latLong[1] = getCoord(idx, body);

            //// Print coordinate results
            //System.out.println(latLong[0]);
            //System.out.println(latLong[1]);
        }
        catch (Exception e) {
            e.printStackTrace();
            return  null;
        }


        return latLong;
    }

    //// Purpose:
    /// Takes a location in the form of a string (could be zip code only or the actual address) and prints the result
    /// (string) of all grocery stores near the location. It calls the convertToLatLong() function to convert the
    /// given location into latitude and longitude coordinates since the Google Places API requires coordinates to
    /// get the nearby locations.
    public void getStores(String location) {
        // Set up the Field Mask headers
        Map<String, String> headers = new HashMap<>();
        String fieldMaskString = "places.displayName,places.formattedAddress,places.id";
        headers.put("x-goog-fieldmask", fieldMaskString);
        headers.put("x-goog-api-key", googleApiKey);
        HeaderProvider headerProvider = FixedHeaderProvider.create(headers);

        try {
            double[] latLong;

            latLong = convertToLatLong(location);

            if (latLong == null) {
                System.out.println("Something went wrong when getting the coordinates.");
                return;
            }

            // Extract the coords so they can be usable
            double latitude = latLong[0];
            double longitude = latLong[1];

            // Build settings object for the client
            PlacesSettings placesSettings = PlacesSettings.newBuilder().setHeaderProvider(headerProvider)
                    .setCredentialsProvider(NoCredentialsProvider.create()).build();

            // Create the client using the settings
            PlacesClient placesClient = PlacesClient.create(placesSettings);

            // Build center
            LatLng center = LatLng.newBuilder().setLatitude(latitude).setLongitude(longitude).build();

            // Build circle (area to search)
            Circle circle = Circle.newBuilder().setCenter(center).setRadius(radius).build();

            // Create the location restriction using a circle
            SearchNearbyRequest.LocationRestriction locationRestriction
                    = SearchNearbyRequest.LocationRestriction.newBuilder()
                    .setCircle(circle)
                    .build();

            // Search Nearby Request builder
            SearchNearbyRequest request = SearchNearbyRequest.newBuilder()
                    .setLocationRestriction(locationRestriction)
                    .addIncludedTypes(locationType)
                    .setMaxResultCount(10)
                    .build();

            // Call Nearby Search and output the response to the console
            SearchNearbyResponse response = placesClient.searchNearby(request);

            System.out.println(response);
        }
        catch (Exception e) {
            System.err.println("An  error occurred: " + e.getMessage());
        }

    }

    //// Helper functions
    private double getCoord(int idx, String body) { // Extract coordinate from JSON string
        String coordString = "";
        idx += 6;

        while (body.charAt(idx) != ',') {
            coordString += body.charAt(idx);
            ++idx;
        }

        double coord = Double.parseDouble(coordString);
        return coord;
    }

    private boolean isZipCode(String location) {

        // All US zipcodes are 5 digits long
        if (location.length() < 6) {

            for (int i = 0; i < location.length(); ++i) {
                if (location.charAt(i) < 48 || location.charAt(i) > 57) {
                    return false;
                }
            }
            return true;
        }

        return false;
    }
}
