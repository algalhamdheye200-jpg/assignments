// Task 1: JSON round trip
const product = {
  id: 101,
  name: "Wireless Mouse",
  price: 799.5,
  inStock: true,
  tags: ["electronics", "accessories"],
  createdOn: new Date(),
  discount: undefined,
  getLabel() {
    return `${this.name} - Rs.${this.price}`;
  }
};

const json = JSON.stringify(product);
console.log("Stringified:", json);

const parsed = JSON.parse(json);
console.log("Parsed:", parsed);

/*
 - getLabel(): functions are not valid JSON values, so JSON.stringify skips the property. The parsed object has no getLabel.
 - discount: undefined is not a JSON value, so a property whose value is undefined is left out entirely.
 - createdOn: a Date is converted with its toJSON() method to an ISO string like "2026-12-11T20:39:00.000Z".
   JSON.parse does not turn it back into a Date, so parsed.createdOn is a plain string (use new Date(parsed.createdOn) to restore it).
*/
console.log("typeof parsed.createdOn:", typeof parsed.createdOn);
console.log("has getLabel:", "getLabel" in parsed, "| has discount:", "discount" in parsed);
