///////////////////////// Variables /////////////////////////
/// Document elements
const recipeButtons = document.querySelectorAll(".recipe");
const statusOutput = document.querySelector("#status-output");

/*
function buttonAction(event) {

    // Get the ID of the selected button
    const buttonID = event.currentTarget.id;

    // Send the recipe ID to Java
    fetch("/api/recipe?id=" + encodeURIComponent(buttonID))
        .then(response => response.text())
        .then(data => {
            console.log(data);
        })
        .catch(error => {
            console.error(error);
        });
} */

function buttonAction(event) {

    // Get the ID of the selected recipe
    const buttonID = event.currentTarget.id;

    // Clear previously displayed items
    statusOutput.innerHTML = "";

    // Show the output container
    statusOutput.classList.remove("hidden");

    // Send the recipe ID to Java
    fetch("/api/recipe?id=" + encodeURIComponent(buttonID))
        .then(response => response.json())
        .then(data => {

            // Iterate through the returned grocery items
            for (let item of data) {

                createGroceryItem(
                    item.name,
                    item.price,
                    item.location
                );
            }
        })
        .catch(error => {
            console.error(error);
        });
}

// Create and display an individual grocery item
function createGroceryItem(name, price, location) {

    // Create a new div element
    const item = document.createElement("div");

    // Assign the CSS class
    item.classList.add("grocery-item");

    // Create the item name
    const itemName = document.createElement("h3");
    itemName.textContent = name;

    // Create the item price
    const itemPrice = document.createElement("p");
    itemPrice.textContent = "Price: $" + price;

    // Create the store location
    const itemLocation = document.createElement("p");
    itemLocation.textContent = "Location: " + location;

    // Append the information to the grocery item
    item.appendChild(itemName);
    item.appendChild(itemPrice);
    item.appendChild(itemLocation);

    // Append the grocery item to the output container
    statusOutput.appendChild(item);
}

// Add event listeners to recipe buttons
recipeButtons.forEach(button => {
    button.addEventListener("click", buttonAction);
});