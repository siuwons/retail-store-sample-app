// Cart page: quantity stepper, remove with undo. Every control is a plain form
// POST that works without JavaScript; this script sends the same forms with
// fetch and refreshes the cart in place.
(function () {
  const UNDO_MS = 8000;
  const status = document.getElementById("cart-status");
  let undoTimer = null;
  let pausedLeft = 0;
  let timerStart = 0;

  function basket() {
    return document.getElementById("basket");
  }

  function badge() {
    return document.querySelector("#go-cart span");
  }

  async function post(url, form) {
    const res = await fetch(url, {
      method: "POST",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: new URLSearchParams(new FormData(form)),
    });
    if (!res.ok) throw new Error("HTTP " + res.status);
  }

  // Re-render the basket and header badge from the server's /cart page.
  async function refresh() {
    const res = await fetch("/cart", { headers: { Accept: "text/html" } });
    if (!res.ok) throw new Error("HTTP " + res.status);
    const doc = new DOMParser().parseFromString(await res.text(), "text/html");
    basket().innerHTML = doc.getElementById("basket").innerHTML;
    const newBadge = doc.querySelector("#go-cart span");
    if (newBadge && badge()) badge().textContent = newBadge.textContent;
  }

  function clearStatus() {
    clearTimeout(undoTimer);
    undoTimer = null;
    status.replaceChildren();
  }

  function showError() {
    clearStatus();
    const msg = document.createElement("div");
    msg.className =
      "cart-error bg-red-50 text-red-700 border border-red-300 rounded-lg px-4 py-3 shadow";
    msg.textContent = status.dataset.error;
    status.append(msg);
  }

  function startTimer(ms) {
    timerStart = Date.now();
    pausedLeft = ms;
    undoTimer = setTimeout(clearStatus, ms);
  }

  function showUndo(name, productId, quantity) {
    clearStatus();
    const bar = document.createElement("div");
    bar.className =
      "cart-snackbar flex items-center justify-between gap-4 bg-gray-800 text-white rounded-lg pl-4 shadow";
    const text = document.createElement("span");
    text.textContent = name + " removed.";
    const undo = document.createElement("button");
    undo.type = "button";
    undo.className =
      "cart-undo min-w-[44px] min-h-[44px] px-4 font-semibold underline";
    undo.textContent = status.dataset.undo;
    undo.setAttribute("aria-label", status.dataset.undo + ": " + name);
    undo.addEventListener("click", async () => {
      clearTimeout(undoTimer);
      undo.disabled = true;
      try {
        const body = new FormData();
        body.set("productId", productId);
        body.set("quantity", quantity);
        const res = await fetch("/cart", {
          method: "POST",
          headers: {
            Accept: "application/json",
            "Content-Type": "application/x-www-form-urlencoded",
          },
          body: new URLSearchParams(body),
        });
        if (!res.ok) throw new Error("HTTP " + res.status);
        await refresh();
        clearStatus();
      } catch (e) {
        showError();
      }
    });
    bar.append(text, undo);
    // Pause the 8 second timer while the snackbar is hovered or focused.
    const pause = () => {
      if (!undoTimer) return;
      clearTimeout(undoTimer);
      pausedLeft -= Date.now() - timerStart;
    };
    const resume = () => {
      if (undo.disabled || bar.matches(":hover, :focus-within")) return;
      startTimer(Math.max(pausedLeft, 1000));
    };
    bar.addEventListener("mouseenter", pause);
    bar.addEventListener("focusin", pause);
    bar.addEventListener("mouseleave", resume);
    bar.addEventListener("focusout", resume);
    status.append(bar);
    startTimer(UNDO_MS);
  }

  document.addEventListener("submit", async (event) => {
    const form = event.target;
    if (!form.matches("form.cart-update, form.cart-remove")) return;
    event.preventDefault();
    const line = form.closest(".cart-item");
    const buttons = line ? line.querySelectorAll("button") : [];
    // One request per line at a time.
    if (line && line.dataset.busy) return;
    if (line) line.dataset.busy = "1";
    buttons.forEach((b) => (b.disabled = true));
    const removing = form.classList.contains("cart-remove");
    const data = new FormData(form);
    try {
      await post(form.action, form);
      await refresh();
      if (removing) {
        showUndo(data.get("name"), data.get("productId"), data.get("quantity"));
      } else {
        clearStatus();
      }
    } catch (e) {
      // Restore the line to its server state, then show the error.
      try {
        await refresh();
      } catch (_) {
        buttons.forEach((b) => (b.disabled = false));
        if (line) delete line.dataset.busy;
      }
      showError();
    }
  });
})();
