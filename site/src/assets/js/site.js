const menuButton = document.querySelector("[data-menu-button]");
const menuList = document.getElementById("main-menu");

if (menuButton && menuList) {
  const compactNavigation = window.matchMedia("(max-width: 760px)");

  function syncNavigation() {
    menuButton.hidden = !compactNavigation.matches;
    if (compactNavigation.matches) {
      if (!menuButton.dataset.initialized) menuList.hidden = true;
      menuButton.dataset.initialized = "true";
    } else {
      menuList.hidden = false;
      menuButton.setAttribute("aria-expanded", "false");
    }
  }

  menuButton.addEventListener("click", () => {
    const expanded = menuButton.getAttribute("aria-expanded") === "true";
    menuButton.setAttribute("aria-expanded", String(!expanded));
    menuList.hidden = expanded;
  });

  menuList.addEventListener("click", (event) => {
    if (event.target.closest("a") && compactNavigation.matches) {
      menuList.hidden = true;
      menuButton.setAttribute("aria-expanded", "false");
    }
  });

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && compactNavigation.matches && !menuList.hidden) {
      menuList.hidden = true;
      menuButton.setAttribute("aria-expanded", "false");
      menuButton.focus();
    }
  });

  compactNavigation.addEventListener("change", syncNavigation);
  syncNavigation();
}
