export {};

interface LibraryItem {
  id: number;
  title: string;
  author: string;
  copies: number;
  isbn?: string;
}

// Derived types: NewItem, ItemUpdate, ItemSummary, CatalogRecord
type NewItem = Omit<LibraryItem, "id">;                  // the program assigns id
type ItemUpdate = Partial<NewItem>;                      // any subset of fields
type ItemSummary = Pick<LibraryItem, "title" | "author">;
type CatalogRecord = Readonly<Required<LibraryItem>>;

// Loan tuple type
type Loan = [itemId: number, borrower: string, days: number];

const inventory: LibraryItem[] = [];
let nextId = 1;

function addItem(item: NewItem): LibraryItem {
  const newItem: LibraryItem = { id: nextId, ...item };
  nextId++;
  inventory.push(newItem);
  return newItem;
}

function updateItem(id: number, changes: ItemUpdate): LibraryItem | undefined {
  const index = inventory.findIndex(i => i.id === id);
  if (index === -1) {
    return undefined;
  }
  inventory[index] = { ...inventory[index], ...changes };
  return inventory[index];
}

function getField<K extends keyof LibraryItem>(item: LibraryItem, key: K): LibraryItem[K] {
  return item[key];
}

function findItem(id: number): LibraryItem {
  const item = inventory.find(i => i.id === id);
  if (item === undefined) {
    throw new Error(`No item with id ${id}`);
  }
  return item;
}

function toSummary(item: LibraryItem): ItemSummary {
  return { title: item.title, author: item.author };
}

// Add items and print inventory
addItem({ title: "Clean Code", author: "Robert C. Martin", copies: 3 });
addItem({ title: "Refactoring", author: "Martin Fowler", copies: 2 });

console.log("Inventory:");
for (const item of inventory) {
  const summary = toSummary(item);
  console.log(`${item.id}. ${summary.title} by ${summary.author} (${getField(item, "copies")} copies)`);
}
console.log();

// Update copies
const updated = updateItem(2, { copies: 5 });
if (updated !== undefined) {
  console.log(`Updated copies of "${getField(updated, "title")}": ${getField(updated, "copies")}`);
}
console.log();

// Print loans
const loans: Loan[] = [
  [1, "Amit", 14],
  [2, "Priya", 7]
];
console.log("Loans:");
for (const loan of loans) {
  const [itemId, borrower, days] = loan;
  console.log(`${borrower} borrowed "${findItem(itemId).title}" for ${days} days`);
}
console.log();

// Print a read-only catalog record
const source = findItem(2);
const record: CatalogRecord = { ...source, isbn: source.isbn ?? "N/A" };
console.log(`Catalog Record: ${record.id} | ${record.title} | ISBN: ${record.isbn}`);

// record.copies = 10;
//   error TS2540: Cannot assign to 'copies' because it is a read-only property.
// const bad: CatalogRecord = { ...source };
//   Error: Property 'isbn' is optional in type ... but required in type 'Readonly<Required<LibraryItem>>'.
