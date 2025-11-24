window.USE_API = window.USE_API ?? true;
window.API_BASE = window.API_BASE ?? "http://localhost:8080/api";
const API_TIMEOUT = 12000;
const API_DISABLED_ERR = "Backend integration is required. Please keep USE_API=true so the server endpoints remain reachable.";

window.formatPrice = function formatPrice(value) {
  const num = Number(value ?? 0);
  return num.toLocaleString("en-PH", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
};

function ensureApiEnabled() {
  if (!window.USE_API) {
    throw new Error(API_DISABLED_ERR);
  }
}

window.ApiHttp = async function apiHttp(
  path,
  { method = "GET", headers = {}, body, timeoutMs = API_TIMEOUT, token } = {},
) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), timeoutMs);

  const res = await fetch(window.API_BASE + path, {
    method,
    headers: {
      Accept: "application/json",
      ...(body instanceof FormData ? {} : { "Content-Type": "application/json" }),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    body: body instanceof FormData ? body : body ? JSON.stringify(body) : undefined,
    signal: ctrl.signal,
  }).catch((err) => {
    throw new Error(err.name === "AbortError" ? "Request timeout" : err.message);
  });

  clearTimeout(timer);

  if (!res.ok) {
    const msg = await res.text().catch(() => res.statusText);
    throw new Error(`${res.status} ${res.statusText} — ${msg}`);
  }

  const text = await res.text();
  try {
    return text ? JSON.parse(text) : null;
  } catch {
    return text;
  }
};

window.Api = {
  token() {
    return localStorage.getItem("jwt") || null;
  },

  pets: {
    list: () => ApiHttp("/pets", { token: Api.token() }),
    get: (id) => ApiHttp(`/pets/${id}`, { token: Api.token() }),
    create: (pet) => ApiHttp("/pets", { method: "POST", body: pet, token: Api.token() }),
    update: (pet) => ApiHttp(`/pets/${pet.id}`, { method: "PUT", body: pet, token: Api.token() }),
    remove: (id) => ApiHttp(`/pets/${id}`, { method: "DELETE", token: Api.token() }),
    uploadPhoto: (id, file) => {
      const fd = new FormData();
      fd.append("file", file);
      return ApiHttp(`/pets/${id}/photo`, { method: "POST", body: fd, token: Api.token() });
    },
    addProcedure: (id, proc) => ApiHttp(`/pets/${id}/procedures`, {
      method: "POST",
      body: proc,
      token: Api.token(),
    }),
    updateProcedure: (petId, procedureId, body) => ApiHttp(`/pets/${petId}/procedures/${procedureId}`, {
      method: "PUT",
      body,
      token: Api.token(),
    }),
    deleteProcedure: (petId, procedureId) => ApiHttp(`/pets/${petId}/procedures/${procedureId}`, {
      method: "DELETE",
      token: Api.token(),
    }),
  },

  owners: {
    list: () => ApiHttp("/owners", { token: Api.token() }),
    search: (term) => {
      const q = new URLSearchParams({ q: term ?? "" }).toString();
      return ApiHttp(`/owners/search?${q}`, { token: Api.token() });
    },
    get: (id) => ApiHttp(`/owners/${id}`, { token: Api.token() }),
    create: (owner) => ApiHttp("/owners", { method: "POST", body: owner, token: Api.token() }),
    update: (owner) => ApiHttp(`/owners/${owner.id}`, { method: "PUT", body: owner, token: Api.token() }),
    remove: (id) => ApiHttp(`/owners/${id}`, { method: "DELETE", token: Api.token() }),
  },

  appts: {
    list: () => ApiHttp("/appointments", { token: Api.token() }),
    listForVet: (name) => ApiHttp(`/appointments?vet=${encodeURIComponent(name)}`, { token: Api.token() }),
    listUnassigned: () => ApiHttp("/appointments?unassigned=true", { token: Api.token() }),
    get: (id) => ApiHttp(`/appointments/${id}`, { token: Api.token() }),
    create: (appt) => ApiHttp("/appointments", { method: "POST", body: appt, token: Api.token() }),
    update: (appt) => ApiHttp(`/appointments/${appt.id}`, { method: "PUT", body: appt, token: Api.token() }),
    approve: (id) => ApiHttp(`/appointments/${id}/approve`, { method: "POST", token: Api.token() }),
    done: (id) => ApiHttp(`/appointments/${id}/done`, { method: "POST", token: Api.token() }),
    remove: (id) => ApiHttp(`/appointments/${id}`, { method: "DELETE", token: Api.token() }),
  },

  rx: {
    list: () => ApiHttp("/prescriptions", { token: Api.token() }),
    get: (id) => ApiHttp(`/prescriptions/${id}`, { token: Api.token() }),
    create: (rx) => ApiHttp("/prescriptions", { method: "POST", body: rx, token: Api.token() }),
    update: (rx) => ApiHttp(`/prescriptions/${rx.id}`, { method: "PUT", body: rx, token: Api.token() }),
    remove: (id) => ApiHttp(`/prescriptions/${id}`, { method: "DELETE", token: Api.token() }),
    dispense: (id) => ApiHttp(`/prescriptions/${id}/dispense`, { method: "POST", token: Api.token() }),
    archive: (id, archived) => ApiHttp(`/prescriptions/${id}/archive?archived=${archived}`, {
      method: "PATCH",
      token: Api.token(),
    }),
  },

  users: {
    list: () => ApiHttp("/users", { token: Api.token() }),
    get: (id) => ApiHttp(`/users/${id}`, { token: Api.token() }),
    create: (user) => ApiHttp("/users", { method: "POST", body: user, token: Api.token() }),
    update: (user) => ApiHttp(`/users/${user.id}`, { method: "PUT", body: user, token: Api.token() }),
    remove: (id) => ApiHttp(`/users/${id}`, { method: "DELETE", token: Api.token() }),
  },

  reports: {
    summary: (period, from, to) => {
      const params = new URLSearchParams({
        period,
        ...(from ? { from } : {}),
        ...(to ? { to } : {}),
      }).toString();
      return ApiHttp(`/reports/summary?${params}`, { token: Api.token() });
    },
    log: (from, to) => {
      const params = new URLSearchParams({ from, to }).toString();
      return ApiHttp(`/ops/log?${params}`, { token: Api.token() });
    },
  },

  inventory: {
    list: () => ApiHttp("/inventory", { token: Api.token() }),
    get: (id) => ApiHttp(`/inventory/${id}`, { token: Api.token() }),
    create: (item) => ApiHttp("/inventory", { method: "POST", body: item, token: Api.token() }),
    update: (item) => ApiHttp(`/inventory/${item.id}`, { method: "PUT", body: item, token: Api.token() }),
    remove: (id) => ApiHttp(`/inventory/${id}`, { method: "DELETE", token: Api.token() }),
  },

  billing: {
    list: () => ApiHttp("/billing", { token: Api.token() }),
    get: (id) => ApiHttp(`/billing/${id}`, { token: Api.token() }),
    create: (record) => ApiHttp("/billing", { method: "POST", body: record, token: Api.token() }),
    pay: (id) => ApiHttp(`/billing/${id}/pay`, { method: "POST", token: Api.token() }),
    remove: (id) => ApiHttp(`/billing/${id}`, { method: "DELETE", token: Api.token() }),
  },

  sales: {
    list: () => ApiHttp("/sales", { token: Api.token() }),
    summary: (days = 7) => ApiHttp(`/sales/summary?days=${days}`, { token: Api.token() }),
    stream: () => new EventSource(`${window.API_BASE}/sales/stream`),
  },

  doctors: {
    list: () => ApiHttp("/doctors", { token: Api.token() }),
    get: (id) => ApiHttp(`/doctors/${id}`, { token: Api.token() }),
    create: (doctor) => ApiHttp("/doctors", { method: "POST", body: doctor, token: Api.token() }),
    update: (doctor) => ApiHttp(`/doctors/${doctor.id}`, { method: "PUT", body: doctor, token: Api.token() }),
    remove: (id) => ApiHttp(`/doctors/${id}`, { method: "DELETE", token: Api.token() }),
  },
};

const DB_KEY = "pawcare_recent";
function db() {
  const raw = localStorage.getItem(DB_KEY);
  return raw ? JSON.parse(raw) : { recent: [] };
}
function saveRecent(data) {
  localStorage.setItem(DB_KEY, JSON.stringify(data));
}
function pushRecent(text) {
  const data = db();
  data.recent.unshift({ text, ts: Date.now() });
  data.recent = data.recent.slice(0, 20);
  saveRecent(data);
}
function clearRecent() {
  saveRecent({ recent: [] });
}

window.renderRecent = function renderRecent(el) {
  const entries = db().recent;
  const clearBtn = document.createElement("div");
  clearBtn.className = "mb-2";
  clearBtn.innerHTML = `<button class='border px-3 py-1 rounded-md text-sm hover:bg-gray-50' onclick='window._clearRecent()'>Clear recent activity</button>`;
  el.innerHTML = "";
  el.appendChild(clearBtn);
  const wrap = document.createElement("div");
  wrap.innerHTML = entries.length
    ? entries.map((i) => `<div class='text-sm'>${new Date(i.ts).toLocaleString()} — ${i.text}</div>`).join("")
    : `<div class='text-gray-500'>Nothing yet.</div>`;
  el.appendChild(wrap);
};

window._clearRecent = () => {
  clearRecent();
  const el = document.getElementById("recentList");
  if (el) {
    window.renderRecent(el);
  }
};

async function repoListPets() {
  ensureApiEnabled();
  return Api.pets.list();
}

async function repoGetPet(id) {
  ensureApiEnabled();
  return Api.pets.get(id);
}

async function repoAddPet(pet, file) {
  ensureApiEnabled();
  const created = await Api.pets.create(pet);
  if (file) {
    try {
      await Api.pets.uploadPhoto(created.id, file);
    } catch (err) {
      console.warn("Photo upload failed:", err.message);
    }
  }
  pushRecent(`Added pet: ${created.name}`);
  return created;
}

async function repoUpdatePet(pet) {
  ensureApiEnabled();
  const updated = await Api.pets.update(pet);
  pushRecent(`Updated pet: ${updated.name}`);
  return updated;
}

async function repoDeletePet(id) {
  ensureApiEnabled();
  await Api.pets.remove(id);
  pushRecent(`Deleted pet #${id}`);
}

async function repoListOwners() {
  ensureApiEnabled();
  return Api.owners.list();
}

async function repoSearchOwners(term) {
  ensureApiEnabled();
  return Api.owners.search(term);
}

async function repoGetOwner(id) {
  ensureApiEnabled();
  return Api.owners.get(id);
}

async function repoAddOwner(owner) {
  ensureApiEnabled();
  const created = await Api.owners.create(owner);
  pushRecent(`Added owner: ${created.fullName}`);
  return created;
}

async function repoUpdateOwner(owner) {
  ensureApiEnabled();
  const updated = await Api.owners.update(owner);
  pushRecent(`Updated owner: ${updated.fullName}`);
  return updated;
}

async function repoListAppts() {
  ensureApiEnabled();
  return Api.appts.list();
}

async function repoGetAppt(id) {
  ensureApiEnabled();
  return Api.appts.get(id);
}

async function repoAddAppt(appt) {
  ensureApiEnabled();
  const created = await Api.appts.create(appt);
  pushRecent(`Created appointment for ${created.owner}`);
  return created;
}

async function repoUpdateAppt(appt) {
  ensureApiEnabled();
  const updated = await Api.appts.update(appt);
  pushRecent(`Updated appointment #${updated.id}`);
  return updated;
}

async function repoDeleteAppt(id) {
  ensureApiEnabled();
  await Api.appts.remove(id);
  pushRecent(`Deleted appointment #${id}`);
}

async function repoApproveAppt(id) {
  ensureApiEnabled();
  await Api.appts.approve(id);
  pushRecent(`Approved appointment #${id}`);
}

async function repoDoneAppt(id) {
  ensureApiEnabled();
  await Api.appts.done(id);
  pushRecent(`Marked appointment #${id} as done`);
}

async function repoListRx() {
  ensureApiEnabled();
  return Api.rx.list();
}

async function repoGetRx(id) {
  ensureApiEnabled();
  return Api.rx.get(id);
}

async function repoAddRx(rx) {
  ensureApiEnabled();
  const created = await Api.rx.create(rx);
  pushRecent(`Issued prescription for ${created.pet}`);
  return created;
}

async function repoUpdateRx(rx) {
  ensureApiEnabled();
  const updated = await Api.rx.update(rx);
  pushRecent(`Updated prescription #${updated.id}`);
  return updated;
}

async function repoDeleteRx(id) {
  ensureApiEnabled();
  await Api.rx.remove(id);
  pushRecent(`Deleted prescription #${id}`);
}

async function repoDispenseRx(id) {
  ensureApiEnabled();
  await Api.rx.dispense(id);
  pushRecent(`Dispensed prescription #${id}`);
}

async function repoArchiveRx(id, archived = true) {
  ensureApiEnabled();
  await Api.rx.archive(id, archived);
  pushRecent(`${archived ? "Archived" : "Unarchived"} prescription #${id}`);
}

async function repoListUsers() {
  ensureApiEnabled();
  return Api.users.list();
}

async function repoGetUser(id) {
  ensureApiEnabled();
  return Api.users.get(id);
}

async function repoAddUser(user) {
  ensureApiEnabled();
  const created = await Api.users.create(user);
  pushRecent(`Added user: ${created.name}`);
  return created;
}

async function repoUpdateUser(user) {
  ensureApiEnabled();
  const updated = await Api.users.update(user);
  pushRecent(`Updated user: ${updated.name}`);
  return updated;
}

async function repoDeleteUser(id) {
  ensureApiEnabled();
  await Api.users.remove(id);
  pushRecent(`Deleted user #${id}`);
}

async function repoSummary(period, from, to) {
  ensureApiEnabled();
  return Api.reports.summary(period, from, to);
}

async function repoAddProcedure(petId, procedure) {
  ensureApiEnabled();
  procedure.vet = typeof getUserName === "function" ? getUserName() : procedure.vet;
  await Api.pets.addProcedure(petId, procedure);
  pushRecent(`Added procedure for pet #${petId}: ${procedure.name || procedure.procedure || ""}`);
}

async function repoUpdateProcedure(petId, procedureId, updated) {
  ensureApiEnabled();
  await Api.pets.updateProcedure(petId, procedureId, updated);
  pushRecent(`Updated procedure #${procedureId} for pet #${petId}`);
}

async function repoDeleteProcedure(petId, procedureId) {
  ensureApiEnabled();
  await Api.pets.deleteProcedure(petId, procedureId);
  pushRecent(`Deleted procedure #${procedureId} for pet #${petId}`);
}

window.repoCreateAppt = repoAddAppt;
window.repoCreateRx = repoAddRx;
window.repoCreateUser = repoAddUser;

window.fileToDataURL = function fileToDataURL(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = (e) => resolve(e.target.result);
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
};

