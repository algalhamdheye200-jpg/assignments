export {};

interface Vehicle {
  id?: number;
  brand?: string;
  model?: string;
}

// Use Required: every property is mandatory
type RegisteredVehicle = Required<Vehicle>;

// Use Readonly on top of Required: no property can be reassigned
type LockedVehicle = Readonly<RegisteredVehicle>;

// Create vehicle object
const vehicle: LockedVehicle = { id: 101, brand: "Toyota", model: "Innova" };

// Display vehicle details
console.log(`Vehicle ID: ${vehicle.id}`);
console.log(`Vehicle Brand: ${vehicle.brand}`);
console.log(`Vehicle Model: ${vehicle.model}`);

// Try modifying vehicle brand
// vehicle.brand = "Honda";
//   error TS2540: Cannot assign to 'brand' because it is a read-only property.

// Leaving out model gives:
//   Property 'model' is missing in type '{ id: number; brand: string; }' but required in type 'Readonly<Required<Vehicle>>'.

// Try this: Readonly is a compile-time check only. The JavaScript object is still mutable at runtime.
// Object.freeze(vehicle) would block changes at runtime too.
