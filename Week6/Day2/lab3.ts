export {};

interface Book {
  id: number;
  title: string;
  author: string;
  price: number;
}

// Create Partial utility type
type UpdateBook = Partial<Book>;

// Create original book object
const book: Book = { id: 1, title: "Clean Code", author: "Robert C. Martin", price: 500 };

// Create update object (only the price)
const priceUpdate: UpdateBook = { price: 600 };

// Merge: later properties overwrite earlier ones; the original stays unchanged
const updatedBook: Book = { ...book, ...priceUpdate };

console.log(`Original Book Price: ${book.price}`);
console.log(`Updated Book Price: ${updatedBook.price}`);

// Try this: const priceUpdate: Book = { price: 600 };
//   Error: Type '{ price: number; }' is missing the following properties from type 'Book': id, title, author
