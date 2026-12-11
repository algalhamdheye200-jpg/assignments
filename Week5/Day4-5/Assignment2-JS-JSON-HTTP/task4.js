// Task 4: Create a Promise - check stock
const stock = { pen: 10, book: 3, bag: 0 };

function checkStock(item, qty) {
  return new Promise((resolve, reject) => {
    setTimeout(() => {
      if ((stock[item] ?? 0) >= qty) {
        resolve(`${qty} ${item}(s) available`);
      } else {
        reject(new Error(`Out of stock: ${item}`));
      }
    }, 1000);
  });
}

console.log("Checking stock...");

checkStock("pen", 5)
  .then(msg => console.log(msg))
  .catch(err => console.log(err.message))
  .finally(() => console.log("Stock check complete"));

checkStock("book", 5)
  .then(msg => console.log(msg))
  .catch(err => console.log(err.message))
  .finally(() => console.log("Stock check complete"));

checkStock("bag", 1)
  .then(msg => console.log(msg))
  .catch(err => console.log(err.message))
  .finally(() => console.log("Stock check complete"));

/*
Order of output:
  Checking stock...        (synchronous, printed immediately)
  5 pen(s) available       (after ~1 s)
  Stock check complete
  Out of stock: book
  Stock check complete
  Out of stock: bag
  Stock check complete
"Checking stock..." prints first because the three calls only schedule timers; the callbacks
run later from the event loop. The timers fire in the order they were set, and each one is its own
macrotask, so one promise chain (.then/.catch then .finally) finishes completely before the next timer fires.
*/
