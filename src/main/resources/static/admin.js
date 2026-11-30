const loginView = document.querySelector("#login-view");
const reportsView = document.querySelector("#reports-view");
const detailView = document.querySelector("#detail-view");
const logoutButton = document.querySelector("#logout");
const tokenKey = "graffiti-admin-token";

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, (character) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);
}

function formatDate(value) {
    if (!value) return "Unknown date";
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? "Unknown date" : date.toLocaleString();
}

function show(view) {
    loginView.hidden = view !== "login";
    reportsView.hidden = view !== "reports";
    detailView.hidden = view !== "detail";
    logoutButton.hidden = view === "login";
}

async function api(path, options = {}) {
    const token = sessionStorage.getItem(tokenKey);
    const response = await fetch(path, {
        ...options,
        headers: {
            ...(options.body ? { "Content-Type": "application/json" } : {}),
            ...(token ? { Authorization: `Bearer ${token}` } : {}),
            ...options.headers
        }
    });

    if (response.status === 401) {
        sessionStorage.removeItem(tokenKey);
        show("login");
        throw new Error("Your session expired. Please sign in again.");
    }
    if (!response.ok) {
        const message = await response.text();
        throw new Error(message || `Request failed (${response.status})`);
    }
    return response.status === 204 ? null : response.json();
}

async function loadReports() {
    const list = document.querySelector("#reports-list");
    const error = document.querySelector("#reports-error");
    error.textContent = "";
    list.innerHTML = '<p class="muted">Loading reports…</p>';

    try {
        const reports = await api("/api/users/admin/reports");
        if (!reports.length) {
            list.innerHTML = '<p class="empty">There are no reported users.</p>';
            return;
        }
        list.innerHTML = reports.map((report) => `
      <button class="report-row" type="button" data-user-id="${escapeHtml(report.reportedUserId)}">
        <span><strong>${escapeHtml(report.nickname || `User ${report.reportedUserId}`)}</strong>
          <p>Reported user ID: ${escapeHtml(report.reportedUserId)}</p></span>
        <span class="report-count">${escapeHtml(report.reportCount)} reports →</span>
      </button>
    `).join("");
    } catch (exception) {
        list.innerHTML = "";
        error.textContent = exception.message;
    }
}

function originChain(drawing, drawingsById) {
    const chain = [];
    const visited = new Set();
    let current = drawing;

    while (current && !visited.has(String(current.id))) {
        visited.add(String(current.id));
        chain.unshift(current);
        current = current.originId == null
            ? null
            : drawingsById.get(String(current.originId));
    }

    return chain;
}

function artworkMarkup(post, layers) {
    const visibleLayers = layers.filter((layer) => layer.imageUrl);
    const baseUrl = post.backgroundImageUrl || visibleLayers[0]?.imageUrl;

    if (!baseUrl) {
        return '<div class="artwork-placeholder">No image available</div>';
    }

    const overlays = post.backgroundImageUrl
        ? visibleLayers
        : visibleLayers.slice(1);

    return `
      <div class="artwork-frame">
        <img src="${escapeHtml(baseUrl)}" alt="Artwork before this drawing">
        ${overlays.map((layer) =>
        `<img class="overlay" src="${escapeHtml(layer.imageUrl)}" alt="Drawing layer">`
    ).join("")}
      </div>
    `;
}
function drawingPairsMarkup(post, user) {
    const drawings = post.drawings || [];
    const drawingsById = new Map(
        drawings.map((drawing) => [String(drawing.id), drawing])
    );

    return drawings
        .filter((drawing) =>
            String(drawing.userId) === String(user.id) && drawing.imageUrl
        )
        .map((drawing) => {
            const chain = originChain(drawing, drawingsById);
            const before = chain.slice(0, -1);
            const after = chain;

            return `
              <article class="drawing-review">
                <div class="drawing-author">
                  ${user.profileImageUrl
                ? `<img class="drawing-avatar" src="${escapeHtml(user.profileImageUrl)}" alt="">`
                : '<span class="drawing-avatar avatar-placeholder"></span>'}
                  <div>
                    <strong>${escapeHtml(user.nickname)}</strong>
                    <p>Post ${escapeHtml(post.id)} · ${escapeHtml(formatDate(drawing.createdAt))}</p>
                  </div>
                </div>
                <div class="drawing-pair">
                  <div>
                    <p class="drawing-label">Before</p>
                    ${artworkMarkup(post, before)}
                  </div>
                  <div>
                    <p class="drawing-label">After</p>
                    ${artworkMarkup(post, after)}
                  </div>
                </div>
              </article>
            `;
        })
        .join("");
}

async function loadDetail(userId) {
    const error = document.querySelector("#detail-error");
    const content = document.querySelector("#user-detail");
    error.textContent = "";
    content.innerHTML = '<p class="muted">Loading user details…</p>';
    show("detail");

    try {
        const detail = await api(`/api/admin/reports/${encodeURIComponent(userId)}`);
        const user = detail.user;
        content.innerHTML = `
      <article class="profile">
        ${user.profileImageUrl
            ? `<img class="avatar" src="${escapeHtml(user.profileImageUrl)}" alt="">`
            : '<div class="avatar"></div>'}
        <div>
          <p class="eyebrow">REPORTED USER</p>
          <h2>${escapeHtml(user.nickname)}</h2>
          <p>${escapeHtml(user.email)}${user.bio ? ` · ${escapeHtml(user.bio)}` : ""}</p>
          <p class="status">${user.active ? "ACTIVE" : "INACTIVE"} · ${user.verified ? "VERIFIED" : "UNVERIFIED"} · Joined ${escapeHtml(formatDate(user.createdAt))}</p>
        </div>
        <div class="profile-actions">
          ${user.active
                    ? `<button class="button button-danger" type="button"
                 data-admin-action="deactivate" data-user-id="${escapeHtml(user.id)}">
                 Deactivate account
               </button>`
                    : '<span class="muted">Account is inactive</span>'}
          <button class="button button-danger" type="button"
              data-admin-action="delete-reports" data-user-id="${escapeHtml(user.id)}">
            Delete all reports
          </button>
        </div>
      </article>

      <section>
        <div class="section-heading"><h3>Report reasons</h3></div>
        <div class="reasons">
          ${detail.reports.length ? detail.reports.map((report) => `
            <article class="reason">
              <p>${escapeHtml(report.reason)}</p>
              <small>Reported by ${escapeHtml(report.reporterNickname)} · ${escapeHtml(formatDate(report.reportDate))}</small>
            </article>
          `).join("") : '<p class="empty">No report reasons found.</p>'}
        </div>
      </section>

      <section>
          <div class="section-heading"><h3>Drawings made by this user</h3></div>
          <div class="drawing-reviews">
            ${detail.posts.map((post) => drawingPairsMarkup(post, user)).join("")
                || '<p class="empty">No active drawings found.</p>'}
          </div>
        </section>
    `;
    } catch (exception) {
        content.innerHTML = "";
        error.textContent = exception.message;
    }
}

document.querySelector("#login-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const error = document.querySelector("#login-error");
    error.textContent = "";

    const form = new FormData(event.currentTarget);
    try {
        const response = await fetch("/auth/login", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                email: form.get("email"),
                password: form.get("password")
            })
        });
        if (!response.ok) throw new Error("Invalid credentials or account cannot sign in.");

        const result = await response.json();
        if (String(result.role).toLowerCase() !== "admin") {
            throw new Error("This console is restricted to administrators.");
        }

        sessionStorage.setItem(tokenKey, result.accessToken);
        show("reports");
        await loadReports();
    } catch (exception) {
        sessionStorage.removeItem(tokenKey);
        error.textContent = exception.message;
    }
});

document.querySelector("#reports-list").addEventListener("click", (event) => {
    const row = event.target.closest("[data-user-id]");
    if (row) loadDetail(row.dataset.userId);
});
document.querySelector("#user-detail").addEventListener("click", async (event) => {
    const button = event.target.closest("[data-admin-action]");
    if (!button) return;

    const { adminAction, userId } = button.dataset;
    const message = adminAction === "deactivate"
        ? "Deactivate this user account?"
        : "Permanently delete every report for this user?";

    if (!window.confirm(message)) return;

    button.disabled = true;
    const error = document.querySelector("#detail-error");
    error.textContent = "";

    try {
        if (adminAction === "deactivate") {
            await api(`/api/users/admin/${encodeURIComponent(userId)}/deactivate`, {
                method: "POST"
            });
            await loadDetail(userId);
        } else if (adminAction === "delete-reports") {
            await api(`/api/admin/reports/${encodeURIComponent(userId)}`, {
                method: "DELETE"
            });
            await loadReports();
            show("reports");
        }
    } catch (exception) {
        error.textContent = exception.message;
        button.disabled = false;
    }
});

document.querySelector("#back").addEventListener("click", () => show("reports"));
document.querySelector("#refresh").addEventListener("click", loadReports);
logoutButton.addEventListener("click", () => {
    sessionStorage.removeItem(tokenKey);
    show("login");
});

if (sessionStorage.getItem(tokenKey)) {
    show("reports");
    loadReports();
} else {
    show("login");
}