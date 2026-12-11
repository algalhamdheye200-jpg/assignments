// Task 3: Read nested JSON
const orderJSON = '{"orderId": 1042, "customer": {"name": "Ravi", "city": "Pune"},' +
  '"items": [{"item": "Pen", "price": 20, "qty": 5},' +
  '{"item": "Book", "price": 350, "qty": 2},' +
  '{"item": "Bag", "price": 900, "qty": 1}]}';

const order = JSON.parse(orderJSON);

// Customer name and city
console.log(`Customer: ${order.customer.name}, City: ${order.customer.city}`);

// Each item using map() and a template literal
const lines = order.items.map(i => `${i.item} × ${i.qty} = ₹${i.price * i.qty}`);
lines.forEach(line => console.log(line));

// Order total using reduce()
const total = order.items.reduce((sum, i) => sum + i.price * i.qty, 0);
console.log(`Order total: ₹${total}`);

// Add status and print formatted JSON
order.status = "PLACED";
console.log(JSON.stringify(order, null, 2));
