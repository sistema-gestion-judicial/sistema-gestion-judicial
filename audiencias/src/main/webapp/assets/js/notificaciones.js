document.addEventListener("DOMContentLoaded", () => {
  const ctx = window.APP_CONTEXT || "";
  const csrfToken = document.querySelector('meta[name="csrf-token"]')?.content || "";
  const listEl = document.getElementById("notifList");
  const markAllBtn = document.getElementById("markAllReadBtn");
  const tabs = [...document.querySelectorAll(".tab-button")];

  let notifications = [];
  let activeFilter = "all";

  const profileButton = document.getElementById("profileButton");
  const profileMenu = document.getElementById("profileMenu");
  if (profileButton && profileMenu) {
    profileButton.addEventListener("click", () => {
      const expanded = profileButton.getAttribute("aria-expanded") === "true";
      profileButton.setAttribute("aria-expanded", String(!expanded));
      profileMenu.classList.toggle("is-open", !expanded);
    });
    document.addEventListener("click", (e) => {
      if (e.target instanceof Node && !profileButton.contains(e.target) && !profileMenu.contains(e.target)) {
        profileButton.setAttribute("aria-expanded", "false");
        profileMenu.classList.remove("is-open");
      }
    });
  }

  function updateTabs(total, unread, readCount) {
    const allBtn = document.getElementById("notifTabAll");
    const unreadBtn = document.getElementById("notifTabUnread");
    const readBtn = document.getElementById("notifTabRead");
    if (allBtn) allBtn.textContent = `Todas (${total})`;
    if (unreadBtn) unreadBtn.textContent = `Sin leer (${unread})`;
    if (readBtn) readBtn.textContent = `Leídas (${readCount})`;
    if (markAllBtn) markAllBtn.disabled = unread === 0;
  }

  function render() {
    if (!listEl) return;
    listEl.replaceChildren();

    const visible = notifications.filter((n) => {
      if (activeFilter === "unread") return !n.read;
      if (activeFilter === "read") return n.read;
      return true;
    });

    if (visible.length === 0) {
      const p = document.createElement("p");
      p.style.cssText = "margin: 12px 0; color: var(--muted); font-size: 13px; text-align: center;";
      p.textContent = activeFilter === "unread"
        ? "No tienes notificaciones sin leer."
        : "No hay notificaciones registradas.";
      listEl.append(p);
      return;
    }

    visible.forEach((n, index) => {
      const article = document.createElement("article");
      article.style.cssText = n.read
        ? `display:flex; gap:16px; align-items:center; padding:16px 20px;${index < visible.length - 1 ? " border-bottom:1px solid var(--line);" : ""}`
        : "display:flex; gap:16px; align-items:center; padding:16px 20px; background:#e9ece6; border-radius:10px; margin-bottom:12px;";

      const icon = document.createElement("span");
      icon.setAttribute("aria-hidden", "true");
      icon.style.cssText = "width:24px; height:24px; color:var(--muted); flex-shrink:0; display:inline-flex; align-items:center; justify-content:center;";
      icon.innerHTML = `<svg viewBox="0 0 24 24" fill="none" width="22" height="22"><rect x="3" y="4" width="18" height="18" rx="2" stroke="currentColor" stroke-width="1.5"/><line x1="16" y1="2" x2="16" y2="6" stroke="currentColor" stroke-width="1.5"/><line x1="8" y1="2" x2="8" y2="6" stroke="currentColor" stroke-width="1.5"/><line x1="3" y1="10" x2="21" y2="10" stroke="currentColor" stroke-width="1.5"/></svg>`;

      const textWrap = document.createElement("div");
      textWrap.style.cssText = "flex:1; min-width:0;";
      const h3 = document.createElement("h3");
      h3.style.cssText = "margin:0; font-size:14px; font-weight:700; color:var(--ink);";
      h3.textContent = n.title;
      const msg = document.createElement("p");
      msg.style.cssText = "margin:4px 0 0; font-size:13px; color:var(--muted);";
      msg.textContent = n.message;
      const when = document.createElement("span");
      when.style.cssText = "display:block; margin-top:4px; font-size:12px; color:var(--muted);";
      when.textContent = n.createdAt || "";
      textWrap.append(h3, msg, when);

      const actions = document.createElement("div");
      actions.style.cssText = "display:flex; align-items:center; gap:16px;";
      if (!n.read) {
        const badge = document.createElement("span");
        badge.style.cssText = "color:#2563eb; font-size:13px; font-weight:700; display:flex; align-items:center; gap:6px;";
        badge.innerHTML = `<span style="font-size:18px;">&bull;</span> Nueva`;
        actions.append(badge);
      }
      if (n.caseNumber) {
        const btn = document.createElement("button");
        btn.className = "page-button";
        btn.type = "button";
        btn.style.cssText = "font-weight:600; padding:0 16px; height:36px;";
        btn.textContent = "Ver Audiencia";
        btn.addEventListener("click", async () => {
          if (!n.read) {
            await post({ action: "markRead", id: String(n.id) }).catch(() => {});
          }
          window.location.href = `${ctx}/resumenAudiencia.jsp?expediente=${encodeURIComponent(n.caseNumber)}`;
        });
        actions.append(btn);
      }

      article.append(icon, textWrap, actions);
      listEl.append(article);
    });
  }

  async function post(params) {
    const res = await fetch(`${ctx}/notificaciones`, {
      method: "POST",
      credentials: "same-origin",
      headers: { "Content-Type": "application/x-www-form-urlencoded", "X-CSRF-Token": csrfToken },
      body: new URLSearchParams(params)
    });
    if (res.status === 401) {
      window.location.assign(`${ctx}/login`);
      return null;
    }
    return res.json();
  }

  async function load() {
    try {
      const res = await fetch(`${ctx}/notificaciones`, { credentials: "same-origin" });
      if (res.status === 401) {
        window.location.assign(`${ctx}/login`);
        return;
      }
      const body = await res.json();
      if (res.ok && body.ok) {
        notifications = body.notifications || [];
        updateTabs(body.total || 0, body.unread || 0, body.readCount || 0);
      } else {
        notifications = [];
        updateTabs(0, 0, 0);
      }
    } catch (e) {
      notifications = [];
      updateTabs(0, 0, 0);
    }
    render();
  }

  tabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      tabs.forEach((t) => t.setAttribute("aria-selected", "false"));
      tab.setAttribute("aria-selected", "true");
      activeFilter = tab.dataset.filter || "all";
      render();
    });
  });

  if (markAllBtn) {
    markAllBtn.addEventListener("click", async () => {
      markAllBtn.disabled = true;
      const body = await post({ action: "markAllRead" }).catch(() => null);
      if (body && body.ok) {
        notifications = body.notifications || [];
        updateTabs(body.total || 0, body.unread || 0, body.readCount || 0);
        render();
      } else {
        markAllBtn.disabled = false;
      }
    });
  }

  load();
});
