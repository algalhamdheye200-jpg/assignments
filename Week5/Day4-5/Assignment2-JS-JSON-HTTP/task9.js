// Task 9: Task 7 rewritten with async / await
const postBox = document.getElementById("post");
const statusEl = document.getElementById("status");
const loading = document.getElementById("loading");
const titles = document.getElementById("titles");

async function getPostAsync(id) {
  postBox.textContent = "";
  statusEl.className = "";
  statusEl.textContent = "";
  loading.hidden = false;
  try {
    const res = await fetch(`https://jsonplaceholder.typicode.com/posts/${id}`);
    if (!res.ok) throw new Error(`Request failed with status ${res.status}`);
    const post = await res.json();

    const title = document.createElement("h3");
    title.textContent = post.title;
    const body = document.createElement("p");
    body.textContent = post.body;
    postBox.append(title, body);
    statusEl.textContent = `Post ${id}`;
    console.log(post);
  } catch (err) {
    console.log(err.message);
    statusEl.className = "error";
    statusEl.textContent = err.message.includes("404") ? "Post not found (404)" : `Error: ${err.message}`;
  } finally {
    loading.hidden = true;   // always hide the loading message
  }
}

// Load posts 1, 2 and 3 one after another
async function loadPostsInOrder() {
  titles.textContent = "";
  for (const id of [1, 2, 3]) {
    try {
      const res = await fetch(`https://jsonplaceholder.typicode.com/posts/${id}`);
      if (!res.ok) throw new Error(`Request failed with status ${res.status}`);
      const post = await res.json();
      console.log(`Post ${id}: ${post.title}`);
      const li = document.createElement("li");
      li.textContent = post.title;
      titles.appendChild(li);
    } catch (err) {
      console.log(`Post ${id} failed: ${err.message}`);
    }
  }
}

document.getElementById("getBtn").addEventListener("click", () => {
  const id = document.getElementById("postId").value.trim();
  if (!id) {
    statusEl.className = "error";
    statusEl.textContent = "Please enter a post ID.";
    return;
  }
  getPostAsync(id);
});
document.getElementById("seqBtn").addEventListener("click", loadPostsInOrder);
