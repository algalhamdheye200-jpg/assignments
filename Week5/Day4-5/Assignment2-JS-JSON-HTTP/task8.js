// Task 8: Fetch POST - create a post (run in the browser console or Node 18+)
async function createPost() {
  const newPost = { title: "My first post", body: "Created with fetch POST", userId: 1 };
  try {
    const res = await fetch("https://jsonplaceholder.typicode.com/posts", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(newPost)
    });
    console.log("Status:", res.status);
    // 201 Created: the request succeeded and a new resource was created on the server.
    // (JSONPlaceholder fakes it: it returns id 101 but does not actually save the post.)
    if (!res.ok) throw new Error(`Request failed with status ${res.status}`);
    const data = await res.json();
    console.log("Server response:", data);
    console.log("New post id:", data.id);
  } catch (err) {
    console.log("Error:", err.message);
  }
}

createPost();
