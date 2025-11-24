/* ===========================================================
   Paw Care Vet Clinic — Main App Script (Frontend)
   =========================================================== */

/* ===== DEMO LOGIN (simple credentials per role) ===== */
const DEMO_USERS = {
  admin:        { username: "admin",        password: "admin123" },
  vet:          { username: "vet",          password: "vet123" },
  receptionist: { username: "reception",    password: "reception123" },
  pharmacist:   { username: "pharm",        password: "pharm123" }
};

window.tryLogin = function(username, password, role) {
  if (!role) return { ok: false, msg: "Please select a role first." };
  const acct = DEMO_USERS[role];
  if (!acct) return { ok: false, msg: "Unknown role. Pick one from the left." };

  if (username !== acct.username || password !== acct.password) {
    return { ok: false, msg: "Invalid username or password for the selected role." };
  }

  localStorage.setItem("role", role);
  localStorage.setItem("userDisplayName", username);
  return { ok: true };
};

/* ===== Log out ===== */
window.logout = function() {
  localStorage.removeItem("role");
  localStorage.removeItem("userDisplayName");
  location.href = "index.html";
};

/* ===== Role & Sidebar ===== */
const CONFIG = {
  admin:        ["dashboard","pet-records","appointments","prescriptions","reports","manage-users"],
  vet:          ["dashboard","pet-records","appointments","prescriptions","reports"],
  receptionist: ["dashboard","pet-records","appointments"],
  pharmacist:   ["prescriptions"]
};

const LABEL = {
  "dashboard":"Dashboard",
  "pet-records":"Pet Records",
  "appointments":"Appointments",
  "prescriptions":"Prescriptions",
  "reports":"Reports",
  "manage-users":"Manage Users"
};

const ROLE_COPY = {
  admin:{ welcome:"Full access. Manage users, pets, appointments, and prescriptions." },
  vet:{ welcome:"Review/approve appointments and issue prescriptions." },
  receptionist:{ welcome:"Create appointments and manage client check-ins." },
  pharmacist:{ welcome:"View/dispense prescriptions and print PDFs." }
};

window.getRole = function(){ return localStorage.getItem("role") || ""; };
window.getUserName = function(){ return localStorage.getItem("userDisplayName") || ""; };

window.ensureLoggedIn = function(){
  if(!localStorage.getItem("role")) location.href="index.html";
};

window.renderSidebar = function(container, role, activeFile){
  container.innerHTML="";
  (CONFIG[role]||[]).forEach(key=>{
    const btn=document.createElement("button");
    btn.className="px-4 py-3 text-left rounded-md font-medium text-gray-700 hover:bg-[var(--soft-teal)] hover:text-white transition";
    btn.textContent=LABEL[key];
    btn.onclick=()=>location.href=`${key}.html`;
    if(`${key}.html`===activeFile) btn.classList.add("bg-[var(--soft-teal)]","text-white");
    container.appendChild(btn);
  });
};

window.ROLE_COPY = ROLE_COPY;

/* ===== Dashboard Quick Actions ===== */
window.renderQuickActions = function(el,role){
  el.innerHTML="";
  const make = (title,href,icon)=> {
    const b=document.createElement("button");
    b.className="text-left w-full bg-[#f7fbfb] hover:bg-[#eef6f6] border border-gray-200 rounded-xl p-5 shadow-soft";
    b.innerHTML=`<div class='text-2xl mb-2'>${icon}</div><div class='font-semibold'>${title}</div>`;
    b.onclick=()=>location.href=href;
    return b;
  };
  const map={
    admin:[make("Add Pet Record","pet-records.html","➕"),make("Create Appointment","appointments.html","📅"),make("Manage Users","manage-users.html","👥"),make("Issue Prescription","prescriptions.html","💊"),make("View Reports","reports.html","📈")],
    vet:[make("Review Appointments","appointments.html","📅"),make("Issue Prescription","prescriptions.html","💊"),make("View Reports","reports.html","📈"),make("View Pet Records","pet-records.html","🐾")],
    receptionist:[make("Create Appointment","appointments.html","📅"),make("Add Pet Record","pet-records.html","➕"),make("View Pet Records","pet-records.html","🐾")],
    pharmacist:[make("View Prescriptions","prescriptions.html","💊"),make("Dispense & Print","prescriptions.html","🖨️"),make("View Pet Records","pet-records.html","🐾")]
  };
  (map[role]||[]).forEach(btn=>el.appendChild(btn));
};

/* ===== Global Error Handler (helps on desktop builds without DevTools) ===== */
if(!window.__pawcare_error_handler_installed){
  window.__pawcare_error_handler_installed = true;
  window.addEventListener('error', function(e){
    try{
      const msg = e?.message || 'Unknown script error';
      console && console.error && console.error('GlobalError:', e?.error||e);
      alert('Error: ' + msg);
    }catch(_){/* ignore */}
  });
  window.addEventListener('unhandledrejection', function(e){
    try{
      const reason = e && (e.reason?.message || e.reason || '').toString();
      console && console.error && console.error('UnhandledRejection:', e?.reason||e);
      alert('Error: ' + (reason || 'Unknown promise rejection'));
    }catch(_){/* ignore */}
  });
}

/* ===== Domain Constants & Validation ===== */
window.SPECIES_TO_BREEDS = {
  Canine: [
    "Aspin","Labrador","Golden Retriever","German Shepherd","Poodle","Shih Tzu","Pug","Beagle","Husky","Dachshund","Chihuahua","Rottweiler","French Bulldog","Corgi","Border Collie"
  ],
  Feline: [
    "Puspin","Persian","Siamese","Maine Coon","British Shorthair","American Shorthair","Ragdoll","Scottish Fold","Bengal","Sphynx","Russian Blue","Norwegian Forest","Burmese","Abyssinian","Manx"
  ]
};

window.validatePhone = function(phone){
  const cleaned = (phone||"").replace(/[^0-9+\-()\s]/g,"");
  return cleaned.length >= 7;
};

window.validateEmail = function(email){
  if(!email) return true;
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
};

/* ===== Procedure Catalog & Prices (PHP) ===== */
window.PROCEDURE_CATALOG = {
  'Consultation & Check-up': [
    { name:'Consultation Fee', price:350, medications:'', dosage:'', directions:'' },
    { name:'After 9:00 PM', price:500, medications:'', dosage:'', directions:'' },
    { name:'Emergency Fee', price:800, medications:'', dosage:'', directions:'' },
    { name:'Follow-Up', price:250, medications:'', dosage:'', directions:'' },
    { name:'Pick-up & Delivery Service', price:300, medications:'', dosage:'', directions:'' },
    { name:'Confinement 1st Day', price:1200, medications:'', dosage:'', directions:'' },
    { name:'Succeeding Days', price:1000, medications:'', dosage:'', directions:'' }
  ],
  'Vaccine & Deworming': [
    { name:'Feline 4 in 1', price:1000, medications:'Feline 4-in-1 Vaccine', dosage:'as indicated', directions:'Follow schedule' },
    { name:'Canine 5 in 1', price:1000, medications:'Canine 5-in-1 Vaccine', dosage:'as indicated', directions:'Follow schedule' },
    { name:'Canine 6 in 1', price:1000, medications:'Canine 6-in-1 Vaccine', dosage:'as indicated', directions:'Follow schedule' },
    { name:'Canine 8 in 1', price:1200, medications:'Canine 8-in-1 Vaccine', dosage:'as indicated', directions:'Follow schedule' },
    { name:'Kennel Cough Vaccine', price:500, medications:'KC Vaccine', dosage:'as indicated', directions:'Follow schedule' },
    { name:'Anti-Rabies', price:350, medications:'Anti-Rabies Vaccine', dosage:'as indicated', directions:'Annual booster' },
    { name:'Deworming Canine', price:250, medications:'Anthelmintic', dosage:'per kg', directions:'Repeat as advised' },
    { name:'Deworming Feline', price:200, medications:'Anthelmintic', dosage:'per kg', directions:'Repeat as advised' }
  ],
  'Laboratory Tests': [
    { name:'Complete Blood Count (CBC)', price:550 },
    { name:'Comprehensive Blood Chemistry', price:3550 },
    { name:'Chemistry 24 Panel', price:2950 },
    { name:'Chemistry 10 Panel', price:2250 },
    { name:'X-ray', price:700 },
    { name:'Ultrasound OB', price:800 },
    { name:'Ultrasound', price:800 },
    { name:'Incubator', price:1000 },
    { name:'2D ECHO', price:2500 },
    { name:'ECG', price:1500 },
    { name:'PCR Test', price:3500 },
    { name:'Rivalta Test', price:350 },
    { name:'Urinalysis', price:400 },
    { name:'Fecalysis', price:350 },
    { name:'Immunofluorescence Assay Test', price:1400 },
    { name:'Ear Smear Test', price:300 },
    { name:'Oxygen Chamber', price:1500 },
    { name:'Nebulization Treatment', price:250 },
    { name:'Pet iChip Standard', price:500 },
    { name:'Laser Therapy', price:1500 },
    { name:'Dental Service', price:1500 }
  ],
  'Rapid Tests': [
    { name:'Feline Panleukopenia Virus Drop Test', price:800 },
    { name:'Feline Herpes Virus Drop Test', price:800 },
    { name:'FIV/FeLV Test', price:1100 },
    { name:'Canine Distemper Virus Drop Test', price:800 },
    { name:'Canine Parvo Virus & Corona Virus Drop Test', price:800 },
    { name:'4-in-1 Test', price:1100 },
    { name:'Giardia Drop Test', price:800 }
  ],
  'Surgical Service': [ { name:'Surgical Procedures', price:0 } ],
  'Spaying & Castration': [
    { name:'Feline Spaying (Female)', price:8000 },
    { name:'Feline Castration (Male)', price:6000 },
    { name:'Canine Spaying (Female)', price:14000 },
    { name:'Canine Castration (Male)', price:12000 }
  ]
};

/* ===== Guard ===== */
window.guard=function(pageKey){
  window.ensureLoggedIn();
  const role=window.getRole();
  const allowed=CONFIG[role]||[];
  if(!allowed.includes(pageKey)) location.href="dashboard.html";
};

/* ===== Helpers for Pet Names etc. ===== */
window.petName = async function(id) {
  const pet = await repoGetPet(id);
  return pet ? pet.name : "Unknown Pet";
};

window.ownerForPet = async function(id) {
  const pet = await repoGetPet(id);
  if(!pet) return "Unknown Owner";
  if (pet.owner) return pet.owner;
  if (pet.ownerId){ const o = await repoGetOwner(pet.ownerId); return o? o.fullName : "Unknown Owner"; }
  return "Unknown Owner";
};

