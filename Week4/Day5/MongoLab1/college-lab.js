// MongoDB Setup & Student Database Lab 1: Labs 1 to 4 and practice exercises.
// Run:  mongosh --file college-lab.js        (server on mongodb://localhost:27017)
// In a script `use college` is not available, so getSiblingDB is used instead.

db = db.getSiblingDB("college");
db.dropDatabase(); // start clean so the script can be re-run

const section = t => print("\n==== " + t + " ====");
const ids = cur => cur.toArray().map(d => d.studentId).join(", ");

// ---------------------------------------------------------------- Lab 1
section("Lab 1: create database and collections");
print("current db:", db.getName());
db.createCollection("students", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["studentId", "name", "email", "department", "year"],
      properties: {
        studentId: { bsonType: "string", pattern: "^S[0-9]{3}$" },
        email: { bsonType: "string", pattern: "@" },
        department: { enum: ["CSE", "ECE", "MECH", "IT", "CIVIL"] },
        year: { bsonType: "number", minimum: 1, maximum: 4 },
        gpa: { bsonType: "number", minimum: 0, maximum: 10 }
      }
    }
  }
});
db.createCollection("courses");
db.createCollection("enrollments");
print("collections:", db.getCollectionNames().sort().join(", "));

print("Validator test (must be rejected, year is 6):");
try {
  db.students.insertOne({
    studentId: "S999", name: { first: "Test", last: "User" },
    email: "test@college.edu", department: "CSE", year: 6
  });
  print("ERROR: invalid document was accepted");
} catch (e) {
  print("Rejected as expected:", e.message);
}
printjson(db.getCollectionInfos({ name: "students" })[0].options.validator);

// ---------------------------------------------------------------- Lab 2
section("Lab 2: CRUD");
db.students.insertOne({
  studentId: "S101", name: { first: "Aarav", last: "Sharma" },
  email: "aarav@college.edu", age: 20, department: "CSE", year: 3, gpa: 8.7,
  skills: ["Python", "MongoDB", "Java"],
  address: { city: "Bengaluru", state: "Karnataka" }, scholarship: true
});
db.students.insertMany([
  { studentId: "S102", name: { first: "Diya", last: "Patel" }, email: "diya@college.edu", age: 19, department: "ECE", year: 2, gpa: 7.9, skills: ["C", "Embedded"], address: { city: "Ahmedabad", state: "Gujarat" }, scholarship: false },
  { studentId: "S103", name: { first: "Rohan", last: "Iyer" }, email: "rohan@college.edu", age: 21, department: "CSE", year: 4, gpa: 9.2, skills: ["Java", "Spring", "MongoDB"], address: { city: "Chennai", state: "Tamil Nadu" }, scholarship: true },
  { studentId: "S104", name: { first: "Meera", last: "Nair" }, email: "meera@college.edu", age: 18, department: "MECH", year: 1, gpa: 6.8, skills: ["CAD"], address: { city: "Kochi", state: "Kerala" } },
  { studentId: "S105", name: { first: "Kabir", last: "Singh" }, email: "kabir@college.edu", age: 19, department: "CSE", year: 2, gpa: 5.9, skills: ["Python"], address: { city: "Delhi", state: "Delhi" }, scholarship: false },
  { studentId: "S106", name: { first: "Ananya", last: "Reddy" }, email: "ananya@college.edu", age: 20, department: "IT", year: 3, gpa: 8.1, skills: ["JavaScript", "React", "Node.js"], address: { city: "Hyderabad", state: "Telangana" }, scholarship: true },
  { studentId: "S107", name: { first: "Vikram", last: "Rao" }, email: "vikram@college.edu", age: 22, department: "ECE", year: 4, gpa: 7.2, skills: ["MATLAB", "C"], address: { city: "Bengaluru", state: "Karnataka" }, scholarship: false },
  { studentId: "S108", name: { first: "Sara", last: "Khan" }, email: "sara@college.edu", age: 18, department: "IT", year: 1, gpa: 9.5, skills: ["Python", "SQL"], address: { city: "Mumbai", state: "Maharashtra" }, scholarship: true }
]);
db.courses.insertMany([
  { courseCode: "CS201", title: "Data Structures", department: "CSE", credits: 4, instructor: "Dr. Rao", seats: 60 },
  { courseCode: "CS301", title: "Database Systems", department: "CSE", credits: 4, instructor: "Dr. Menon", seats: 50 },
  { courseCode: "EC201", title: "Digital Electronics", department: "ECE", credits: 3, instructor: "Dr. Gupta", seats: 40 },
  { courseCode: "ME101", title: "Engineering Mechanics", department: "MECH", credits: 3, instructor: "Dr. Thomas", seats: 45 },
  { courseCode: "IT210", title: "Web Technologies", department: "IT", credits: 3, instructor: "Dr. Fernandes", seats: 50 },
  { courseCode: "MA101", title: "Engineering Mathematics", department: "MATH", credits: 4, instructor: "Dr. Bose", seats: 120 }
]);
db.enrollments.insertMany([
  { studentId: "S101", courseCode: "CS301", semester: "2026-ODD", marks: 88, grade: "A" },
  { studentId: "S101", courseCode: "MA101", semester: "2026-ODD", marks: 76, grade: "B" },
  { studentId: "S102", courseCode: "EC201", semester: "2026-ODD", marks: 81, grade: "A" },
  { studentId: "S103", courseCode: "CS301", semester: "2026-ODD", marks: 94, grade: "A+" },
  { studentId: "S103", courseCode: "CS201", semester: "2026-ODD", marks: 85, grade: "A" },
  { studentId: "S104", courseCode: "ME101", semester: "2026-ODD", marks: 67, grade: "C" },
  { studentId: "S104", courseCode: "MA101", semester: "2026-ODD", marks: 58, grade: "D" },
  { studentId: "S105", courseCode: "CS201", semester: "2026-ODD", marks: 49, grade: "F" },
  { studentId: "S106", courseCode: "IT210", semester: "2026-ODD", marks: 90, grade: "A+" },
  { studentId: "S107", courseCode: "EC201", semester: "2026-ODD", marks: 72, grade: "B" },
  { studentId: "S108", courseCode: "IT210", semester: "2026-ODD", marks: 95, grade: "A+" },
  { studentId: "S108", courseCode: "MA101", semester: "2026-ODD", marks: 89, grade: "A" }
]);
print("counts (expect 8, 6, 12):", db.students.countDocuments(), db.courses.countDocuments(), db.enrollments.countDocuments());

print("-- Read");
print("findOne S103:", db.students.findOne({ studentId: "S103" }).name.first);
print("department IT (S106, S108):", ids(db.students.find({ department: "IT" })));
print("city Bengaluru (S101, S107):", ids(db.students.find({ "address.city": "Bengaluru" })));

print("-- Update (on a ninth transfer student)");
db.students.insertOne({
  studentId: "S109", name: { first: "Ishaan", last: "Verma" },
  email: "ishaan@college.edu", age: 20, department: "CIVIL", year: 2, gpa: 7.0,
  skills: ["AutoCAD"], address: { city: "Pune", state: "Maharashtra" }
});
printjson(db.students.updateOne({ studentId: "S109" }, { $set: { phone: "98450 12345" } }));      // 2.4 $set
printjson(db.students.updateOne({ studentId: "S109" }, { $inc: { gpa: 0.5 } }));                  // 2.5 $inc
printjson(db.students.updateOne({ studentId: "S109" }, { $push: { skills: "Revit" } }));          // 2.6 $push
printjson(db.students.updateOne({ studentId: "S109" }, { $addToSet: { skills: "Revit" } }));      // 2.7 no change (modifiedCount 0)
printjson(db.students.updateOne({ studentId: "S109" }, { $unset: { phone: "" } }));               // 2.8 $unset
printjson(db.students.updateOne({ studentId: "S109" }, { $rename: { "address.city": "address.town" } })); // 2.9 $rename
printjson(db.students.updateMany({}, { $set: { status: "active" } }));                           // 2.10 modifiedCount 9
printjson(db.courses.updateOne({ courseCode: "CV101" },
  { $set: { title: "Surveying", department: "CIVIL", credits: 3 } }, { upsert: true }));         // 2.11 upsert
print("S109 now:"); printjson(db.students.findOne({ studentId: "S109" }, { _id: 0 }));

print("-- Delete");
db.enrollments.insertOne({ studentId: "S109", courseCode: "CV101", semester: "2026-ODD", marks: 70, grade: "B" });
printjson(db.students.deleteOne({ studentId: "S109" }));        // deletedCount 1
printjson(db.enrollments.deleteMany({ studentId: "S109" }));    // no foreign keys, so remove by hand
printjson(db.courses.deleteOne({ courseCode: "CV101" }));
print("counts back to (8, 6, 12):", db.students.countDocuments(), db.courses.countDocuments(), db.enrollments.countDocuments());
print("students without status: active (expect 0):", db.students.countDocuments({ status: { $ne: "active" } }));

// ---------------------------------------------------------------- Lab 3
section("Lab 3: query operators");
const q = (label, filter) => print(label.padEnd(10), "->", ids(db.students.find(filter)));
print("-- Comparison");
q("$eq",  { department: { $eq: "CSE" } });
q("$ne",  { department: { $ne: "CSE" } });
q("$gt",  { gpa: { $gt: 8.5 } });
q("$gte", { age: { $gte: 20 } });
q("$lt",  { gpa: { $lt: 7 } });
q("$lte", { year: { $lte: 1 } });
q("$in",  { department: { $in: ["IT", "ECE"] } });
q("$nin", { "address.city": { $nin: ["Bengaluru", "Mumbai"] } });
print("-- Logical");
q("$and", { $and: [{ department: "CSE" }, { gpa: { $gte: 8 } }] });
q("$or",  { $or: [{ year: 1 }, { gpa: { $gt: 9 } }] });
q("$not", { gpa: { $not: { $gte: 7 } } });
q("$nor", { $nor: [{ department: "CSE" }, { scholarship: true }] });
print("-- Element");
q("$exists", { scholarship: { $exists: false } });
print("$type number count (expect 8):", db.students.countDocuments({ gpa: { $type: "number" } }));
print("-- Array");
q("equality", { skills: "Python" });
q("$all",  { skills: { $all: ["Java", "MongoDB"] } });
q("$size", { skills: { $size: 1 } });
q("$elemMatch", { skills: { $elemMatch: { $regex: "^J" } } });
print("-- Pattern");
q("$regex", { "name.last": { $regex: "^r", $options: "i" } });
print("-- Projection, sort, limit, skip");
printjson(db.students.find({}, { _id: 0, studentId: 1, "name.first": 1, gpa: 1 }).toArray());
printjson(db.students.find({}, { _id: 0, studentId: 1, gpa: 1 }).sort({ gpa: -1 }).limit(3).toArray());
print("page 2 (S104, S105, S106):", ids(db.students.find().sort({ studentId: 1 }).skip(3).limit(3)));
print("year 4 count (expect 2):", db.students.countDocuments({ year: 4 }));
print("distinct departments:", db.students.distinct("department"));

// ---------------------------------------------------------------- Lab 4
section("Lab 4: indexes and aggregation");
db.students.createIndex({ studentId: 1 }, { unique: true });
db.students.createIndex({ department: 1, gpa: -1 });
printjson(db.students.getIndexes().map(i => i.name));
const plan = db.students.find({ department: "CSE" }).sort({ gpa: -1 }).explain("executionStats");
print("winning plan stage chain:", JSON.stringify(plan.queryPlanner.winningPlan));
print("Duplicate studentId test (must fail with E11000):");
try {
  db.students.insertOne({ studentId: "S101", name: { first: "Dup", last: "Test" }, email: "dup@college.edu", department: "CSE", year: 1 });
  print("ERROR: duplicate accepted");
} catch (e) {
  print("Rejected as expected:", e.message);
}

print("-- 4.1 average GPA and head-count per department");
printjson(db.students.aggregate([
  { $group: { _id: "$department", avgGpa: { $avg: "$gpa" }, students: { $sum: 1 } } },
  { $sort: { avgGpa: -1 } },
  { $project: { _id: 0, department: "$_id", students: 1, avgGpa: { $round: ["$avgGpa", 2] } } }
]).toArray());

print("-- 4.2 average marks per course with title");
printjson(db.enrollments.aggregate([
  { $group: { _id: "$courseCode", avgMarks: { $avg: "$marks" }, enrolled: { $sum: 1 } } },
  { $lookup: { from: "courses", localField: "_id", foreignField: "courseCode", as: "course" } },
  { $unwind: "$course" },
  { $project: { _id: 0, course: "$course.title", enrolled: 1, avgMarks: { $round: ["$avgMarks", 1] } } },
  { $sort: { avgMarks: -1 } }
]).toArray());

print("-- 4.3 transcript for S101");
printjson(db.enrollments.aggregate([
  { $match: { studentId: "S101" } },
  { $lookup: { from: "courses", localField: "courseCode", foreignField: "courseCode", as: "c" } },
  { $unwind: "$c" },
  { $project: { _id: 0, courseCode: 1, title: "$c.title", credits: "$c.credits", marks: 1, grade: 1 } }
]).toArray());

// ---------------------------------------------------------------- Practice
section("Practice exercises");
print("1 year 2 or 3, gpa >= 8 (S101, S106):", ids(db.students.find({ year: { $in: [2, 3] }, gpa: { $gte: 8 } })));
print("2 no scholarship (S102, S104, S105, S107):", ids(db.students.find({ scholarship: { $ne: true } })));
print("3 CSE with MongoDB (S101, S103):", ids(db.students.find({ department: "CSE", skills: "MongoDB" })));
print("4 top 2 IT students:");
printjson(db.students.find({ department: "IT" }, { _id: 0, "name.first": 1, gpa: 1 }).sort({ gpa: -1 }).limit(2).toArray());
print("5 enrollments with marks < 60 (expect 2):", db.enrollments.countDocuments({ marks: { $lt: 60 } }));
print("6 add lab to ECE:"); printjson(db.students.updateMany({ department: "ECE" }, { $set: { lab: "Electronics Lab" } }));
print("7 4-credit courses:", db.courses.find({ credits: 4 }).toArray().map(c => c.courseCode).join(", "));
print("8 enrollments per grade:");
printjson(db.enrollments.aggregate([{ $group: { _id: "$grade", n: { $sum: 1 } } }, { $sort: { n: -1 } }]).toArray());

print("\nLab finished.");
