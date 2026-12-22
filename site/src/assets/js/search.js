const searchForm = document.querySelector("[data-search-form]");

if (searchForm) {
  const searchInput = searchForm.querySelector("[data-search-input]");
  const results = searchForm.querySelector("[data-search-results]");
  const indexUrl = searchForm.dataset.searchIndex;
  let entriesPromise;

  function loadIndex() {
    if (!entriesPromise) {
      entriesPromise = fetch(indexUrl, { headers: { Accept: "application/json" } }).then((response) => {
        if (!response.ok) throw new Error("Handbook index could not be loaded");
        return response.json();
      });
    }
    return entriesPromise;
  }

  function clearResults() {
    results.replaceChildren();
    results.hidden = true;
    searchInput.setAttribute("aria-expanded", "false");
  }

  function renderResults(matches) {
    results.replaceChildren();
    if (!matches.length) {
      const empty = document.createElement("li");
      empty.className = "search-empty";
      empty.textContent = "No matching handbook pages";
      results.append(empty);
    } else {
      for (const entry of matches) {
        const item = document.createElement("li");
        const link = document.createElement("a");
        const title = document.createElement("strong");
        const summary = document.createElement("span");
        title.textContent = entry.title;
        summary.textContent = entry.summary;
        link.href = entry.url;
        link.append(title, summary);
        item.append(link);
        results.append(item);
      }
    }
    results.hidden = false;
    searchInput.setAttribute("aria-expanded", "true");
  }

  searchForm.addEventListener("submit", (event) => event.preventDefault());
  searchInput.addEventListener("input", async () => {
    const query = searchInput.value.trim().toLocaleLowerCase();
    if (!query) {
      clearResults();
      return;
    }
    try {
      const entries = await loadIndex();
      const matches = entries.filter((entry) => `${entry.title} ${entry.summary} ${entry.text}`.toLocaleLowerCase().includes(query)).slice(0, 8);
      renderResults(matches);
    } catch {
      results.replaceChildren();
      const unavailable = document.createElement("li");
      unavailable.className = "search-empty";
      unavailable.textContent = "Search is unavailable. Use the handbook links instead.";
      results.append(unavailable);
      results.hidden = false;
      searchInput.setAttribute("aria-expanded", "true");
    }
  });

  document.addEventListener("click", (event) => {
    if (!searchForm.contains(event.target)) clearResults();
  });
  document.addEventListener("keydown", (event) => {
    const target = event.target;
    const typing = target instanceof HTMLElement && (target.isContentEditable || /^(INPUT|TEXTAREA|SELECT)$/.test(target.tagName));
    if (event.key === "/" && !typing) {
      event.preventDefault();
      searchInput.focus();
    }
    if (event.key === "Escape" && document.activeElement === searchInput) clearResults();
  });
}
