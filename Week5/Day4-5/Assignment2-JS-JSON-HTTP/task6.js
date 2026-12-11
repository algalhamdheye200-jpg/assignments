// Task 6: Fetch GET with .then() - user directory
const result = document.getElementById("result");
const statusEl = document.getElementById("status");

function loadUsers() {
  result.textContent = "";
  statusEl.className = "";
  statusEl.textContent = "Loading...";

  fetch("https://jsonplaceholder.typicode.com/users")
    .then(response => {
      if (!response.ok) throw new Error(`HTTP error ${response.status}`);
      return response.json();
    })
    .then(users => {
      statusEl.textContent = `${users.length} users loaded.`;
      users.forEach(user => {
        const card = document.createElement("div");
        card.className = "card";

        const name = document.createElement("h3");
        name.textContent = user.name;
        const email = document.createElement("p");
        email.textContent = `Email: ${user.email}`;
        const city = document.createElement("p");
        city.textContent = `City: ${user.address.city}`;

        card.append(name, email, city);
        result.appendChild(card);
      });
    })
    .catch(err => {
      statusEl.className = "error";
      statusEl.textContent = `Could not load users: ${err.message}`;
    });
}

document.getElementById("loadBtn").addEventListener("click", loadUsers);
