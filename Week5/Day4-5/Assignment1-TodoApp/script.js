// To-Do App: DOM manipulation, events, functions and arrays.
const MAX_LENGTH = 25;

const form = document.getElementById("taskForm");
const input = document.getElementById("taskInput");
const list = document.getElementById("taskList");
const message = document.getElementById("message");
const charCount = document.getElementById("charCount");
const summary = document.getElementById("summary");

let tasks = [];   // array of { id, text, completed }
let nextId = 1;

function showMessage(text, type) {
  message.textContent = text;
  message.className = "message " + type;
}

// Validation: not empty, max 25 characters, no duplicates
function validateTask(text) {
  if (text.length === 0) return "Task cannot be empty.";
  if (text.length > MAX_LENGTH) return `Task must not be longer than ${MAX_LENGTH} characters (you have ${text.length}).`;
  if (tasks.some(t => t.text.toLowerCase() === text.toLowerCase())) return "This task already exists.";
  return null;
}

function addTask(text) {
  tasks.push({ id: nextId++, text: text, completed: false });
}

function toggleTask(id) {
  const task = tasks.find(t => t.id === id);
  task.completed = !task.completed;
  return task;
}

function deleteTask(id) {
  const task = tasks.find(t => t.id === id);
  tasks = tasks.filter(t => t.id !== id);
  return task;
}

// Display all tasks
function renderTasks() {
  list.innerHTML = "";
  tasks.forEach(task => {
    const li = document.createElement("li");
    li.dataset.id = task.id;
    if (task.completed) li.classList.add("done");

    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.checked = task.completed;
    checkbox.className = "toggle";

    const span = document.createElement("span");
    span.textContent = task.text;

    const del = document.createElement("button");
    del.textContent = "Delete";
    del.className = "delete";

    li.append(checkbox, span, del);
    list.appendChild(li);
  });

  const done = tasks.filter(t => t.completed).length;
  summary.textContent = tasks.length === 0
    ? "No tasks yet. Add one above."
    : `${tasks.length} task(s), ${done} completed.`;
}

function updateCharCount() {
  const len = input.value.trim().length;
  charCount.textContent = `${len} / ${MAX_LENGTH}`;
  charCount.classList.toggle("over", len > MAX_LENGTH);
  input.classList.toggle("invalid", len > MAX_LENGTH);
}

// Event: add task on submit (button click or Enter)
form.addEventListener("submit", event => {
  event.preventDefault();
  const text = input.value.trim();
  const error = validateTask(text);
  if (error) {
    showMessage(error, "error");
    input.focus();
    return;
  }
  addTask(text);
  renderTasks();
  showMessage(`Task "${text}" added.`, "success");
  input.value = "";          // clear the input field
  updateCharCount();
  input.focus();
});

// Event: live character counter
input.addEventListener("input", updateCharCount);

// Event delegation on the list: complete and delete
list.addEventListener("click", event => {
  const li = event.target.closest("li");
  if (!li) return;
  const id = Number(li.dataset.id);

  if (event.target.classList.contains("toggle")) {
    const task = toggleTask(id);
    showMessage(task.completed ? `Task "${task.text}" marked as completed.` : `Task "${task.text}" marked as not completed.`, "info");
    renderTasks();
  } else if (event.target.classList.contains("delete")) {
    const task = deleteTask(id);
    showMessage(`Task "${task.text}" deleted.`, "error");
    renderTasks();
  }
});

renderTasks();
