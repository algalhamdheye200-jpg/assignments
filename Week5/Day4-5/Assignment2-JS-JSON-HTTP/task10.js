// Task 10: Parallel requests with Promise.all - user dashboard
const BASE = "https://jsonplaceholder.typicode.com";
const dash = document.getElementById("dashboard");
const statusEl = document.getElementById("status");

async function getJSON(url) {
  const res = await fetch(url);
  if (!res.ok) throw new Error(`${url} failed with status ${res.status}`);
  return res.json();
}

function addLine(tag, text) {
  const el = document.createElement(tag);
  el.textContent = text;
  dash.appendChild(el);
  return el;
}

async function showDashboard(id) {
  dash.textContent = "";
  statusEl.className = "";
  statusEl.textContent = "Loading...";
  try {
    console.time("Promise.all");
    const [user, posts, todos] = await Promise.all([
      getJSON(`${BASE}/users/${id}`),
      getJSON(`${BASE}/posts?userId=${id}`),
      getJSON(`${BASE}/todos?userId=${id}`)
    ]);
    console.timeEnd("Promise.all");

    statusEl.textContent = "";
    addLine("h2", user.name);
    addLine("p", `Company: ${user.company.name}`);

    addLine("h3", `Posts: ${posts.length}`);
    const ul = addLine("ul", "");
    posts.slice(0, 3).forEach(p => {
      const li = document.createElement("li");
      li.textContent = p.title;
      ul.appendChild(li);
    });

    const done = todos.filter(t => t.completed).length;
    addLine("h3", "Todos");
    addLine("p", `${done} of ${todos.length} completed`);

    await compareSequential(id);
  } catch (err) {
    statusEl.className = "error";
    statusEl.textContent = `Could not load dashboard: ${err.message}`;
  }
}

// Same three requests, one after another, for timing comparison
async function compareSequential(id) {
  console.time("Sequential awaits");
  await getJSON(`${BASE}/users/${id}`);
  await getJSON(`${BASE}/posts?userId=${id}`);
  await getJSON(`${BASE}/todos?userId=${id}`);
  console.timeEnd("Sequential awaits");
}

/*
Result: Promise.all takes about as long as the slowest single request, while three sequential
awaits take roughly the sum of all three (about 2-3x longer), because each request waits for the
previous one to finish. Exact times vary with the network (and later runs are faster due to caching).
*/

document.getElementById("showBtn").addEventListener("click", () => {
  const id = Number(document.getElementById("userId").value);
  if (!Number.isInteger(id) || id < 1 || id > 10) {
    statusEl.className = "error";
    statusEl.textContent = "Enter a user ID from 1 to 10.";
    return;
  }
  showDashboard(id);
});
