export {};

// ---------------- Part A: Numeric enums ----------------

// Task 1: Default numbering
enum Direction {
  Up,
  Down,
  Left,
  Right
}

console.log("1.", Direction.Up, Direction.Down, Direction.Left, Direction.Right);

// Task 2: Setting your own numbers
enum Priority {
  Low = 1,
  Medium,
  High
}

enum HttpStatus {
  OK = 200,
  NotFound = 404,
  ServerError = 500
}

console.log("2.", Priority.Low, Priority.Medium, Priority.High, "|", HttpStatus.NotFound);

// Task 3: Reverse mapping
console.log("3.", Direction[2]);
const savedPriority = 3; // value read from the database
console.log(`3. Saved value ${savedPriority} means: ${Priority[savedPriority]}`);

// Task 4: Using a numeric enum in a function
function isUrgent(priority: Priority): boolean {
  return priority >= Priority.High;
}

console.log("4.", isUrgent(Priority.Low), isUrgent(Priority.High));
// isUrgent("High");
//   Error: Argument of type '"High"' is not assignable to parameter of type 'Priority'.

// ---------------- Part B: String enums ----------------

// Task 5: A string enum
enum OrderStatus {
  Pending = "PENDING",
  Shipped = "SHIPPED",
  Delivered = "DELIVERED"
}

let status: OrderStatus = OrderStatus.Pending;
status = OrderStatus.Shipped;
console.log("5.", status);
// status = "SHIPPED";
//   Error: Type '"SHIPPED"' is not assignable to type 'OrderStatus'.

// Task 6: A switch over a string enum
function getMessage(s: OrderStatus): string {
  switch (s) {
    case OrderStatus.Pending:
      return "Your order is being prepared";
    case OrderStatus.Shipped:
      return "Your order is on the way";
    case OrderStatus.Delivered:
      return "Your order has arrived";
  }
}

console.log("6.", getMessage(OrderStatus.Shipped));

// Task 7: Listing the values
console.log("7.", Object.values(OrderStatus));
console.log("7.", Object.keys(Direction));
const directionNames = Object.keys(Direction).filter(key => isNaN(Number(key)));
console.log("7.", directionNames);

// Task 8: Checking a plain string
function toOrderStatus(input: string): OrderStatus | undefined {
  const values: string[] = Object.values(OrderStatus);
  if (values.includes(input)) {
    return input as OrderStatus;
  } else {
    return undefined;
  }
}

console.log("8.", toOrderStatus("DELIVERED"), toOrderStatus("LOST"));

/*
Think about it: numeric enum vs string enum
- Numeric enums: use them when the values have an order or are compared (Task 4: priority >= High),
  or when the value is stored compactly as a number (a database column). Reverse mapping (Task 3)
  turns the stored number back into a name. The downside: a log or API response just shows "3",
  which means nothing without the enum.
- String enums: use them when the value is read by people or other systems, like an API response,
  JSON or a log file. "SHIPPED" is self-explanatory, stays stable if members are reordered, and
  Object.values gives a clean list (no reverse-mapping keys). They have no ordering or reverse mapping.
*/
