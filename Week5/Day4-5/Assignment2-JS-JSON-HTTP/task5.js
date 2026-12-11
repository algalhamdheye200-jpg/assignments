// Task 5: Promise chaining - checkout flow
function login(username) {
  return new Promise((resolve, reject) => {
    setTimeout(() => {
      if (!username) reject(new Error("Login failed: username is empty"));
      else {
        console.log(`Logged in as ${username}`);
        resolve({ id: 1, name: username });
      }
    }, 500);
  });
}

function getCart(user) {
  return new Promise(resolve => {
    setTimeout(() => {
      console.log(`Loaded cart for ${user.name}`);
      resolve([
        { item: "Pen", price: 20, qty: 5 },
        { item: "Book", price: 350, qty: 2 }
      ]);
    }, 500);
  });
}

function placeOrder(cart) {
  return new Promise(resolve => {
    setTimeout(() => {
      const count = cart.reduce((n, i) => n + i.qty, 0);
      const total = cart.reduce((s, i) => s + i.price * i.qty, 0);
      resolve(`Order placed: ${count} items, total ₹${total}`);
    }, 500);
  });
}

function checkout(username) {
  return login(username)
    .then(user => getCart(user))
    .then(cart => placeOrder(cart))
    .then(receipt => console.log(receipt))
    .catch(err => console.log(`Error: ${err.message} (getCart and placeOrder were skipped)`));
}

// Run with a valid username, then with an empty one
checkout("Asha").then(() => checkout(""));
