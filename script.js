// Save & Savor frontend demo
// Replace the sample data and demo handlers with calls to your team's backend/API.

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];

const samplePrices = {
  pasta: 1.49,
  "tomato sauce": 2.29,
  "chicken breast": 5.99,
  rice: 3.49,
  broccoli: 2.19
};

let groceryItems = [
  { name: "Pasta", quantity: "1 package", price: 1.49, checked: false },
  { name: "Tomato sauce", quantity: "1 jar", price: 2.29, checked: false },
  { name: "Chicken breast", quantity: "1 lb", price: 5.99, checked: false },
  { name: "Rice", quantity: "1 bag", price: 3.49, checked: false },
  { name: "Broccoli", quantity: "1 head", price: 2.19, checked: false }
];

const recipes = [
  {
    id: "pasta",
    name: "Simple tomato pasta",
    keywords: "pasta tomato vegetarian quick",
    emoji: "🍝",
    time: "20 min",
    servings: 2,
    cost: 2.35,
    ingredients: ["Pasta", "Tomato sauce"]
  },
  {
    id: "chicken",
    name: "Chicken rice bowls",
    keywords: "chicken rice quick",
    emoji: "🥗",
    time: "30 min",
    servings: 2,
    cost: 3.10,
    ingredients: ["Chicken breast", "Rice", "Broccoli"]
  },
  {
    id: "vegetarian",
    name: "Bean & veggie tacos",
    keywords: "vegetarian vegan quick beans",
    emoji: "🌮",
    time: "20 min",
    servings: 2,
    cost: 2.10,
    ingredients: ["Beans", "Tortillas", "Bell pepper"]
  },
  {
    id: "rice",
    name: "Egg fried rice",
    keywords: "rice egg quick",
    emoji: "🍳",
    time: "15 min",
    servings: 2,
    cost: 1.85,
    ingredients: ["Rice", "Eggs", "Green onions"]
  }
];

// Format numbers as US currency
function money(value) {
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency: "USD"
  }).format(value);
}

// Display temporary notifications
function showToast(message) {
  const toast = $("#toast");

  toast.textContent = message;
  toast.classList.add("show");

  window.clearTimeout(showToast.timeout);

  showToast.timeout = window.setTimeout(() => {
    toast.classList.remove("show");
  }, 2600);
}

// Render the grocery list
function renderGroceryList() {
  const container = $("#groceryItems");

  container.innerHTML = "";

  groceryItems.forEach((item, index) => {
    const label = document.createElement("label");

    label.className = `grocery-item${item.checked ? " checked" : ""}`;

    const checkbox = document.createElement("input");

    checkbox.type = "checkbox";
    checkbox.checked = item.checked;

    checkbox.setAttribute(
      "aria-label",
      `Mark ${item.name} as ${item.checked ? "not purchased" : "purchased"}`
    );

    checkbox.addEventListener("change", () => {
      groceryItems[index].checked = checkbox.checked;
      renderGroceryList();
    });

    const check = document.createElement("span");
    check.className = "custom-check";

    const name = document.createElement("span");
    name.className = "item-name";
    name.textContent = item.name;

    const quantity = document.createElement("span");
    quantity.className = "item-quantity";
    quantity.textContent = item.quantity;

    const price = document.createElement("strong");
    price.textContent = money(item.price);

    label.append(checkbox, check, name, quantity, price);

    container.append(label);
  });

  const total = groceryItems.reduce(
    (sum, item) => sum + item.price,
    0
  );

  const checked = groceryItems.filter(
    item => item.checked
  ).length;

  $("#listCount").textContent = groceryItems.length;
  $("#itemStat").textContent = groceryItems.length;
  $("#checkedCount").textContent = checked;
  $("#listTotal").textContent = money(total);
  $("#totalStat").textContent = money(total);

  // Demo comparison uses a fixed sample price gap.
  $("#savingsStat").textContent = money(
    Math.max(0, 22.73 - total)
  );
}

// Add an item to the grocery list
function addGroceryItem(name, price = 1.99) {
  const cleaned = name.trim();

  if (!cleaned) return;

  const existing = groceryItems.find(
    item => item.name.toLowerCase() === cleaned.toLowerCase()
  );

  if (existing) {
    showToast(`${cleaned} is already on your list.`);
    return;
  }

  groceryItems.push({
    name: cleaned,
    quantity: "1 item",
    price,
    checked: false
  });

  renderGroceryList();

  showToast(`${cleaned} added to your grocery list.`);
}

// Add items through the grocery list input
$("#addItemForm").addEventListener("submit", event => {
  event.preventDefault();

  const input = $("#newItem");

  if (!input.value.trim()) return;

  const key = input.value.trim().toLowerCase();

  addGroceryItem(
    input.value,
    samplePrices[key] ?? 1.99
  );

  input.value = "";
});

// Remove checked grocery items
$("#clearChecked").addEventListener("click", () => {
  const before = groceryItems.length;

  groceryItems = groceryItems.filter(
    item => !item.checked
  );

  renderGroceryList();

  showToast(
    before === groceryItems.length
      ? "No checked items to clear."
      : "Checked items removed."
  );
});

// Search available recipes
function renderRecipes(query) {
  const normalized = query.trim().toLowerCase();

  const matches = recipes.filter(recipe =>
    recipe.name.toLowerCase().includes(normalized) ||
    recipe.keywords.includes(normalized) ||
    recipe.ingredients.some(item =>
      item.toLowerCase().includes(normalized)
    )
  );

  const container = $("#recipeResults");

  container.innerHTML = "";

  if (!matches.length) {
    const empty = document.createElement("p");

    empty.className = "muted";

    empty.textContent =
      "No demo recipes matched that search. Try chicken, pasta, rice, or vegetarian.";

    container.append(empty);

    return;
  }

  matches.forEach(recipe => {
    const card = document.createElement("div");
    card.className = "recipe-card";

    const art = document.createElement("div");
    art.className = "food-art food-bowl";
    art.textContent = recipe.emoji;

    const info = document.createElement("div");
    info.className = "recipe-info";

    const tag = document.createElement("span");
    tag.className = "tag";
    tag.textContent = "DEMO RECIPE";

    const title = document.createElement("h3");
    title.textContent = recipe.name;

    const details = document.createElement("p");

    details.textContent =
      `${recipe.time} · Easy · ${recipe.servings} servings`;

    const bottom = document.createElement("div");
    bottom.className = "recipe-bottom";

    const cost = document.createElement("strong");

    cost.textContent = `~${money(recipe.cost)} `;

    const per = document.createElement("small");
    per.textContent = "/ serving";

    cost.append(per);

    const button = document.createElement("button");

    button.className = "text-btn";
    button.textContent = "Add ingredients →";

    button.addEventListener("click", () => {
      recipe.ingredients.forEach(ingredient => {
        const knownPrice =
          samplePrices[ingredient.toLowerCase()] ?? 1.99;

        addGroceryItem(ingredient, knownPrice);
      });

      document.querySelector("#grocery-list").scrollIntoView({
        behavior: "smooth"
      });
    });

    bottom.append(cost, button);

    info.append(tag, title, details, bottom);

    card.append(art, info);

    container.append(card);
  });
}

// Handle recipe search submissions
$("#recipeSearchForm").addEventListener("submit", event => {
  event.preventDefault();

  const query = $("#recipeSearch").value.trim();

  if (!query) {
    showToast("Enter a recipe or ingredient to search.");
    return;
  }

  renderRecipes(query);
});

// Handle popular search filters
$$(".chip").forEach(button => {
  button.addEventListener("click", () => {
    $("#recipeSearch").value = button.dataset.search;

    renderRecipes(button.dataset.search);
  });
});

// Handle the initial recipe cards
$$(".add-recipe").forEach(button => {
  button.addEventListener("click", () => {
    const recipe = recipes.find(
      item => item.id === button.dataset.recipe
    );

    if (!recipe) return;

    recipe.ingredients.forEach(ingredient => {
      addGroceryItem(
        ingredient,
        samplePrices[ingredient.toLowerCase()] ?? 1.99
      );
    });

    document.querySelector("#grocery-list").scrollIntoView({
      behavior: "smooth"
    });
  });
});

// Update the displayed budget
$("#weeklyBudget").addEventListener("input", event => {
  const value = Number(event.target.value);

  if (value > 0) {
    $("#budgetStat").textContent = money(value);
  }
});

// Save user preferences
$("#savePreferences").addEventListener("click", () => {
  const budget = Number($("#weeklyBudget").value);

  if (!budget || budget < 1) {
    showToast("Please enter a weekly budget greater than zero.");
    return;
  }

  $("#budgetStat").textContent = money(budget);

  const diet = $("#diet").selectedOptions[0].textContent;

  const kitchen = $("#kitchen").value;

  const pantry = $("#pantry").value.trim();

  $("#preferencesFeedback").textContent =
    "Preferences saved for this demo session.";

  showToast(
    `Saved: ${diet} · ${kitchen}${pantry ? " · Pantry updated" : ""}`
  );
});

// Handle ZIP code submissions
$("#updateLocation").addEventListener("click", () => {
  const zip = $("#zipCode").value.trim();

  if (!/^[0-9]{5}(?:-[0-9]{4})?$/.test(zip)) {
    showToast("Enter a valid 5-digit ZIP code.");

    $("#zipCode").focus();

    return;
  }

  showToast(
    `ZIP code ${zip} entered. Connect your location service to find nearby stores.`
  );
});

// Explore additional meal ideas
$("#showAllIdeas").addEventListener("click", () => {
  $("#recipeSearch").value = "quick";

  renderRecipes("quick");

  $("#recipes").scrollIntoView({
    behavior: "smooth"
  });
});

// Mobile navigation menu
$("#mobileMenu").addEventListener("click", () => {
  $("#sidebar").classList.toggle("open");
});

// Navigation link behavior
$$(".nav-link").forEach(link => {
  link.addEventListener("click", () => {
    $$(".nav-link").forEach(item =>
      item.classList.remove("active")
    );

    link.classList.add("active");

    $("#sidebar").classList.remove("open");
  });
});

// Initialize the grocery list when the website loads
renderGroceryList();