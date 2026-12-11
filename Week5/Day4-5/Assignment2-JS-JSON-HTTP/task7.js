// Task 7: Fetch with error handling
const postBox = document.getElementById("post");
const statusEl = document.getElementById("status");

function showPost(post) {
  postBox.textContent = "";
  const title = document.createElement("h3");
  title.textContent = post.title;
  const body = document.createElement("p");
  body.textContent = post.body;
  postBox.append(title, body);
}

function getPost(id) {
  postBox.textContent = "";
  statusEl.className = "";
  statusEl.textContent = "Loading...";

  return fetch(`https://jsonplaceholder.typicode.com/posts/${id}`)
    .then(res => {
      // fetch() only rejects on network failures (no connection, DNS, CORS).
      // A 404 is still a valid HTTP response from the server, so the promise resolves;
      // we must check res.ok (status 200-299) ourselves and throw.
      if (!res.ok) throw new Error(`Request failed with status ${res.status}`);
      return res.json();
    })
    .then(post => {
      statusEl.textContent = `Post ${id}`;
      showPost(post);
      console.log(post);
    })
    .catch(err => {
      console.log(err.message);
      statusEl.className = "error";
      statusEl.textContent = err.message.includes("404") ? "Post not found (404)" : `Error: ${err.message}`;
    });
}

document.getElementById("getBtn").addEventListener("click", () => {
  const id = document.getElementById("postId").value.trim();
  if (!id) {
    statusEl.className = "error";
    statusEl.textContent = "Please enter a post ID.";
    return;
  }
  getPost(id);
});

// Tested with IDs 1 and 50 (post shown) and 999 (Post not found (404)).
