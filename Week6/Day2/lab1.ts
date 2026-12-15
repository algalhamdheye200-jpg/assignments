export {};

// Declare a tuple: [Student ID, Student Name, Marks]
const student: [number, string, number] = [101, "Amit", 85];

// Display student details
console.log(`Student ID: ${student[0]}`);
console.log(`Student Name: ${student[1]}`);
console.log(`Marks: ${student[2]}`);

// Use destructuring
const [studentId, studentName, marks] = student;

// Display name in uppercase
console.log(`Student Name in Uppercase: ${studentName.toUpperCase()}`);

// Try this: student = ["Amit", 101, 85];
//   Error: Type 'string' is not assignable to type 'number'.
// Order matters because each position in a tuple has its own fixed type.
