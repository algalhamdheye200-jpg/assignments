export {};

interface Customer {
  id: number;
  name: string;
  email: string;
  password: string;
}

// Use Pick: only name and email
type CustomerContact = Pick<Customer, "name" | "email">;

// Use Omit: everything except password
type PublicCustomer = Omit<Customer, "password">;

// Create objects
const contact: CustomerContact = { name: "Priya", email: "priya@gmail.com" };
const publicInfo: PublicCustomer = { id: 101, name: "Priya", email: "priya@gmail.com" };

// Display details
console.log("Customer Contact Information:");
console.log(`Name: ${contact.name}`);
console.log(`Email: ${contact.email}`);
console.log();
console.log("Customer Public Information:");
console.log(`ID: ${publicInfo.id}`);
console.log(`Name: ${publicInfo.name}`);
console.log(`Email: ${publicInfo.email}`);

// Try this: add password: "secret" to publicInfo
//   Error: Object literal may only specify known properties, and 'password' does not exist in type 'PublicCustomer'.
