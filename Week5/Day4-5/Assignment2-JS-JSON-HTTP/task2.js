// Task 2: Valid or invalid JSON?
function isValidJSON(text) {
  try {
    JSON.parse(text);
    return true;
  } catch (err) {
    console.log(`  Invalid: ${err.message}`);
    return false;
  }
}

const tests = [
  '{"name": "Asha", "age": 25}',   // valid
  "{'name': 'Asha'}",              // invalid: strings and keys must use double quotes, not single quotes
  '{"name": "Asha", "age": 25,}',  // invalid: trailing commas are not allowed
  '[1, 2, 3]',                     // valid: an array is a valid JSON value
  '{name: "Asha"}'                 // invalid: object keys must be double-quoted strings
];

tests.forEach(t => {
  console.log(`${t} ->`);
  console.log(`  ${isValidJSON(t)}`);
});
