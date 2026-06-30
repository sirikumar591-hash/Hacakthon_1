// Globals to store login state
let currentUser = null;
let currentRole = null;
let currentConsumerId = null;
let currentSelectedBillId = null;
let currentSelectedBillAmount = null;

// On Page Load
document.addEventListener("DOMContentLoaded", () => {
    // Make sure login screen is displayed first
    document.getElementById("login-container").style.display = "flex";
    document.getElementById("app-container").style.display = "none";
});

// Panel Switching
function showPanel(panelId, element) {
    // Hide all panels
    const panels = document.querySelectorAll(".panel");
    panels.forEach(p => p.classList.remove("active"));

    // Show selected panel
    const selectedPanel = document.getElementById(panelId);
    if (selectedPanel) {
        selectedPanel.classList.add("active");
    }

    // Toggle active tab style in sidebar
    const navItems = document.querySelectorAll(".nav-item");
    navItems.forEach(item => item.classList.remove("active"));
    if (element) {
        element.classList.add("active");
    }

    // Trigger actions if loading panels
    if (panelId === 'admin-dash') {
        refreshAdminDashboard();
    } else if (panelId === 'admin-consumers') {
        loadConsumersList();
    } else if (panelId === 'admin-ledger') {
        loadLedgerList();
    } else if (panelId === 'admin-settings') {
        loadTariffSettings();
    } else if (panelId === 'consumer-profile') {
        loadConsumerProfile();
    } else if (panelId === 'consumer-bills') {
        loadConsumerBills();
    }
}

// ==============================================
// AUTHENTICATION LOGIC
// ==============================================
function handleLogin() {
    const user = document.getElementById("username").value.trim();
    const pass = document.getElementById("password").value.trim();

    if (!user || !pass) {
        alert("Please enter both username and password.");
        return;
    }

    fetch(`/api/login?username=${encodeURIComponent(user)}&password=${encodeURIComponent(pass)}`, { method: "POST" })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                currentUser = user;
                currentRole = data.role.toUpperCase();
                currentConsumerId = data.consumerId;

                // Hide login, show app
                document.getElementById("login-container").style.display = "none";
                document.getElementById("app-container").style.display = "flex";

                // Setup Sidebar based on role
                document.getElementById("sidebar-role-display").innerText = `Role: ${currentRole} (${user})`;

                if (currentRole === "ADMIN") {
                    document.getElementById("admin-menu").style.display = "flex";
                    document.getElementById("consumer-menu").style.display = "none";
                    showPanel("admin-dash", document.querySelector("#admin-menu .nav-item"));
                } else {
                    document.getElementById("admin-menu").style.display = "none";
                    document.getElementById("consumer-menu").style.display = "flex";
                    showPanel("consumer-profile", document.querySelector("#consumer-menu .nav-item"));
                }
            } else {
                alert("Invalid username or password. Please try again.");
            }
        })
        .catch(err => {
            console.error("Login request error", err);
            alert("Error connecting to the backend server.");
        });
}

function handleLogout() {
    currentUser = null;
    currentRole = null;
    currentConsumerId = null;

    document.getElementById("username").value = "";
    document.getElementById("password").value = "";

    document.getElementById("login-container").style.display = "flex";
    document.getElementById("app-container").style.display = "none";
}

// Self Registration Dialogs
function openSelfRegister() {
    document.getElementById("register-modal").style.display = "flex";
}
function closeRegisterModal() {
    document.getElementById("register-modal").style.display = "none";
}

function registerNewConnectionSubmit() {
    const cid = document.getElementById("reg-cid").value.trim();
    const name = document.getElementById("reg-name").value.trim();
    const addr = document.getElementById("reg-address").value.trim();
    const phone = document.getElementById("reg-phone").value.trim();
    const email = document.getElementById("reg-email").value.trim();
    const phase = document.getElementById("reg-phase").value;
    const type = document.getElementById("reg-type").value;
    const password = document.getElementById("reg-password").value.trim();

    if (!cid || !name || !password) {
        alert("Consumer ID, Name, and Password are required fields.");
        return;
    }

    const payload = {
        consumerId: cid,
        name: name,
        address: addr,
        phone: phone,
        email: email,
        phase: phase,
        connectionType: type,
        password: password
    };

    fetch("/api/consumers/add", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            alert(`Account registered successfully!\nYou can now log in using ID: ${cid}`);
            closeRegisterModal();
            document.getElementById("username").value = cid;
            document.getElementById("password").value = "";
        } else {
            alert(data.message || "Registration failed. ID or Meter number might already be taken.");
        }
    })
    .catch(() => alert("Error communicating with server during registration."));
}

// ==============================================
// 1. ADMIN DASHBOARD ACTIONS
// ==============================================
function refreshAdminDashboard() {
    fetch("/api/stats")
        .then(res => res.json())
        .then(data => {
            document.getElementById("stat-consumers").innerText = data.totalConsumers;
            document.getElementById("stat-energy").innerText = data.totalUnits.toFixed(1);
            document.getElementById("stat-revenue").innerText = `₹${data.totalRevenue.toFixed(2)}`;
            document.getElementById("stat-outstanding").innerText = `₹${data.totalPending.toFixed(2)}`;

            // Render custom HTML/CSS Bar Chart
            const demandChart = document.getElementById("demand-chart");
            demandChart.innerHTML = "";
            
            const demand = data.demand || {};
            const months = Object.keys(demand);
            const values = Object.values(demand);
            const maxVal = Math.max(...values, 100);

            months.forEach(m => {
                const val = demand[m] || 0;
                const percent = (val / maxVal) * 100;

                const column = document.createElement("div");
                column.className = "bar-chart-column";
                column.innerHTML = `
                    <div class="bar-val">${val.toFixed(0)}</div>
                    <div class="bar-pillar" style="height: ${percent}%"></div>
                    <div class="bar-label">${m}</div>
                `;
                demandChart.appendChild(column);
            });

            // Render Donut Graphic
            const totalFin = data.totalRevenue + data.totalPending;
            const paidPct = totalFin > 0 ? (data.totalRevenue / totalFin) * 100 : 0;
            const donutPercent = document.getElementById("donut-percent");
            const donutGraphic = document.getElementById("financial-donut");
            
            donutPercent.innerText = `${paidPct.toFixed(0)}%`;
            donutGraphic.style.background = `conic-gradient(var(--success) 0% ${paidPct}%, var(--danger) ${paidPct}% 100%)`;
        })
        .catch(err => console.error("Error fetching dashboard statistics", err));
}

// ==============================================
// 2. CONSUMER MANAGEMENT ACTIONS
// ==============================================
function loadConsumersList(query = "") {
    fetch(`/api/consumers?search=${encodeURIComponent(query)}`)
        .then(res => res.json())
        .then(list => {
            const tbody = document.getElementById("consumers-table-body");
            tbody.innerHTML = "";

            list.forEach(c => {
                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td>${c.consumerId}</td>
                    <td>${c.name}</td>
                    <td>${c.meterNo}</td>
                    <td>${c.connectionType}</td>
                    <td>${c.phone || '-'}</td>
                    <td>
                        <button class="btn btn-primary" style="padding: 4px 8px; font-size: 0.8rem;" onclick="editConsumer('${c.consumerId}')">Edit</button>
                        <button class="btn btn-success" style="padding: 4px 8px; font-size: 0.8rem; background: var(--danger);" onclick="deleteConsumer('${c.consumerId}')">Delete</button>
                    </td>
                `;
                tbody.appendChild(tr);
            });
        });
}

function editConsumer(cid) {
    fetch(`/api/consumers?id=${encodeURIComponent(cid)}`)
        .then(res => res.json())
        .then(c => {
            document.getElementById("c-id").value = c.consumerId;
            document.getElementById("c-id").readOnly = true;
            document.getElementById("c-name").value = c.name;
            document.getElementById("c-meter").value = c.meterNo;
            document.getElementById("c-address").value = c.address;
            document.getElementById("c-phone").value = c.phone;
            document.getElementById("c-email").value = c.email;
            document.getElementById("c-phase").value = c.phase;
            document.getElementById("c-type").value = c.connectionType;
            document.getElementById("c-password-group").style.display = "none"; // Hide password field on update
            document.getElementById("consumer-form-title").innerText = "Edit Consumer";
        });
}

function clearConsumerForm() {
    document.getElementById("c-id").value = "";
    document.getElementById("c-id").readOnly = false;
    document.getElementById("c-name").value = "";
    document.getElementById("c-meter").value = "MET" + Math.floor(100000 + Math.random() * 900000);
    document.getElementById("c-address").value = "";
    document.getElementById("c-phone").value = "";
    document.getElementById("c-email").value = "";
    document.getElementById("c-phase").selectedIndex = 0;
    document.getElementById("c-type").selectedIndex = 0;
    document.getElementById("c-password").value = "";
    document.getElementById("c-password-group").style.display = "flex";
    document.getElementById("consumer-form-title").innerText = "Register Consumer";
}

function saveConsumer() {
    const id = document.getElementById("c-id").value.trim();
    const name = document.getElementById("c-name").value.trim();
    const meter = document.getElementById("c-meter").value.trim();
    const addr = document.getElementById("c-address").value.trim();
    const phone = document.getElementById("c-phone").value.trim();
    const email = document.getElementById("c-email").value.trim();
    const phase = document.getElementById("c-phase").value;
    const type = document.getElementById("c-type").value;
    const isEdit = document.getElementById("c-id").readOnly;
    const password = document.getElementById("c-password").value.trim();

    if (!id || !name || !meter) {
        alert("Consumer ID, Name, and Meter Number are required.");
        return;
    }

    if (!isEdit && !password) {
        alert("Password is required for registration.");
        return;
    }

    const payload = {
        consumerId: id,
        name: name,
        meterNo: meter,
        address: addr,
        phone: phone,
        email: email,
        phase: phase,
        connectionType: type,
        password: password
    };

    const endpoint = isEdit ? "/api/consumers/update" : "/api/consumers/add";

    fetch(endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            alert(isEdit ? "Consumer updated successfully." : "Consumer registered successfully.");
            clearConsumerForm();
            loadConsumersList();
        } else {
            alert(data.message || "Failed to save consumer details.");
        }
    });
}

function deleteConsumer(cid) {
    if (!confirm(`Are you sure you want to delete Consumer: ${cid}? All billing logs will also be deleted.`)) return;

    fetch(`/api/consumers/delete?id=${encodeURIComponent(cid)}`, { method: "POST" })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                alert("Consumer deleted.");
                loadConsumersList();
                clearConsumerForm();
            } else {
                alert("Failed to delete consumer.");
            }
        });
}

// ==============================================
// 3. BILL GENERATION ACTIONS
// ==============================================
function searchConsumerForBill() {
    const cid = document.getElementById("gen-cid").value.trim();
    if (!cid) {
        alert("Please enter a Consumer ID.");
        return;
    }

    fetch(`/api/consumers?id=${encodeURIComponent(cid)}`)
        .then(res => {
            if (!res.ok) throw new Error();
            return res.json();
        })
        .then(c => {
            document.getElementById("gen-name").value = c.name;
            document.getElementById("gen-type").value = c.connectionType;

            // Fetch latest reading
            fetch(`/api/bills/latest?consumerId=${encodeURIComponent(cid)}`)
                .then(r => r.json())
                .then(data => {
                    document.getElementById("gen-prev").value = data.latestReading;
                    document.getElementById("gen-curr").value = "";
                });
        })
        .catch(() => {
            alert("Consumer connection not found.");
            document.getElementById("gen-name").value = "";
            document.getElementById("gen-type").value = "";
            document.getElementById("gen-prev").value = "";
            document.getElementById("gen-curr").value = "";
        });
}

function collectBillFormPayload() {
    const cid = document.getElementById("gen-cid").value.trim();
    const name = document.getElementById("gen-name").value;
    const type = document.getElementById("gen-type").value;
    const month = document.getElementById("gen-month").value;
    const year = parseInt(document.getElementById("gen-year").value);
    const prev = parseFloat(document.getElementById("gen-prev").value);
    const curr = parseFloat(document.getElementById("gen-curr").value.trim());

    if (!cid || !name || isNaN(curr)) {
        alert("Please search a consumer and enter a valid current reading.");
        return null;
    }

    if (curr < prev) {
        alert("Current reading cannot be less than previous reading.");
        return null;
    }

    return {
        consumerId: cid,
        month: month,
        year: year,
        prevReading: prev,
        currReading: curr
    };
}

function previewCalculatedBill() {
    const payload = collectBillFormPayload();
    if (!billCheckPassed(payload)) return;

    fetch("/api/bills/calculate", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            showInvoiceReceiptText(data.receipt);
        } else {
            alert(data.message || "Failed to calculate invoice preview.");
        }
    });
}

function generateAndSaveBill() {
    const payload = collectBillFormPayload();
    if (!billCheckPassed(payload)) return;

    fetch("/api/bills/add", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            alert("Electricity Bill generated and logged successfully!");
            // Reset
            document.getElementById("gen-cid").value = "";
            document.getElementById("gen-name").value = "";
            document.getElementById("gen-type").value = "";
            document.getElementById("gen-prev").value = "";
            document.getElementById("gen-curr").value = "";
        } else {
            alert(data.message || "Failed to generate bill.");
        }
    });
}

function billCheckPassed(payload) {
    return payload !== null;
}

// ==============================================
// 4. BILLING LEDGER ACTIONS
// ==============================================
function loadLedgerList() {
    const status = document.getElementById("ledger-filter-status").value;
    const type = document.getElementById("ledger-filter-type").value;
    const search = document.getElementById("ledger-search").value.trim();

    fetch(`/api/bills/list?status=${status}&type=${type}&search=${encodeURIComponent(search)}`)
        .then(res => res.json())
        .then(list => {
            const tbody = document.getElementById("ledger-table-body");
            tbody.innerHTML = "";

            list.forEach(b => {
                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td>#${b.billId}</td>
                    <td>${b.consumerId}</td>
                    <td>${b.month} ${b.year}</td>
                    <td>${b.unitsConsumed.toFixed(1)}</td>
                    <td>₹${b.netAmount.toFixed(2)}</td>
                    <td>₹${b.tax.toFixed(2)}</td>
                    <td>₹${b.totalAmount.toFixed(2)}</td>
                    <td>${b.dueDate}</td>
                    <td><span class="badge ${b.status === 'Paid' ? 'badge-paid' : 'badge-unpaid'}">${b.status}</span></td>
                    <td>
                        <button class="btn btn-primary" style="padding: 4px 8px; font-size: 0.8rem;" onclick="viewInvoiceDetails(${b.billId})">Invoice</button>
                        ${b.status === 'Unpaid' ? `<button class="btn btn-success" style="padding: 4px 8px; font-size: 0.8rem;" onclick="markLedgerPaid(${b.billId})">Pay</button>` : ''}
                        <button class="btn btn-success" style="padding: 4px 8px; font-size: 0.8rem; background: var(--danger);" onclick="deleteBillRecord(${b.billId})">Del</button>
                    </td>
                `;
                tbody.appendChild(tr);
            });
        });
}

function markLedgerPaid(billId) {
    if (!confirm(`Mark Bill #${billId} as PAID?`)) return;

    fetch(`/api/bills/pay?billId=${billId}`, { method: "POST" })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                alert(`Bill #${billId} marked as Paid.`);
                loadLedgerList();
            } else {
                alert("Failed to process payment status.");
            }
        });
}

function deleteBillRecord(billId) {
    if (!confirm(`Are you sure you want to delete bill record #${billId}?`)) return;

    fetch(`/api/bills/delete?billId=${billId}`, { method: "POST" })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                alert("Bill record deleted.");
                loadLedgerList();
            } else {
                alert("Failed to delete bill.");
            }
        });
}

function viewInvoiceDetails(billId) {
    fetch(`/api/bills/invoice?billId=${billId}`)
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                showInvoiceReceiptText(data.receipt);
            } else {
                alert("Failed to load invoice receipt.");
            }
        });
}

// Modal handling
function showInvoiceReceiptText(text) {
    document.getElementById("invoice-receipt-content").innerText = text;
    document.getElementById("invoice-modal").style.display = "flex";
}
function closeInvoiceModal() {
    document.getElementById("invoice-modal").style.display = "none";
}

function exportInvoiceAsText() {
    const text = document.getElementById("invoice-receipt-content").innerText;
    const blob = new Blob([text], { type: "text/plain;charset=utf-8" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = `Invoice_Export.txt`;
    link.click();
}

// ==============================================
// 5. TARIFF SETTINGS ACTIONS
// ==============================================
function loadTariffSettings() {
    fetch("/api/rates")
        .then(res => res.json())
        .then(rates => {
            const dom = rates.Domestic;
            const comm = rates.Commercial;

            document.getElementById("rate-d1").value = dom.slab1Rate;
            document.getElementById("rate-d2").value = dom.slab2Rate;
            document.getElementById("rate-d3").value = dom.slab3Rate;
            document.getElementById("rate-d4").value = dom.slab4Rate;
            document.getElementById("rate-dfixed").value = dom.fixedCharge;
            document.getElementById("rate-dtax").value = dom.taxPercent;

            document.getElementById("rate-c1").value = comm.slab1Rate;
            document.getElementById("rate-c2").value = comm.slab2Rate;
            document.getElementById("rate-c3").value = comm.slab3Rate;
            document.getElementById("rate-c4").value = comm.slab4Rate;
            document.getElementById("rate-cfixed").value = comm.fixedCharge;
            document.getElementById("rate-ctax").value = comm.taxPercent;
        });
}

function saveTariffSettings(type) {
    const prefix = type === "Domestic" ? "d" : "c";
    const slab1 = parseFloat(document.getElementById(`rate-${prefix}1`).value);
    const slab2 = parseFloat(document.getElementById(`rate-${prefix}2`).value);
    const slab3 = parseFloat(document.getElementById(`rate-${prefix}3`).value);
    const slab4 = parseFloat(document.getElementById(`rate-${prefix}4`).value);
    const fixed = parseFloat(document.getElementById(`rate-${prefix}fixed`).value);
    const tax = parseFloat(document.getElementById(`rate-${prefix}tax`).value);

    if (isNaN(slab1) || isNaN(fixed) || isNaN(tax)) {
        alert("Please enter valid numerical values.");
        return;
    }

    const payload = {
        connectionType: type,
        slab1Rate: slab1,
        slab2Rate: slab2,
        slab3Rate: slab3,
        slab4Rate: slab4,
        fixedCharge: fixed,
        taxPercent: tax
    };

    fetch("/api/rates/save", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            alert(`${type} tariff rates saved successfully.`);
            loadTariffSettings();
        } else {
            alert("Failed to update rates database logs.");
        }
    });
}

// ==============================================
// 6. CONSUMER PROFILE & BILL LOGS ACTIONS
// ==============================================
function loadConsumerProfile() {
    if (!currentConsumerId) return;

    fetch(`/api/consumers?id=${encodeURIComponent(currentConsumerId)}`)
        .then(res => res.json())
        .then(c => {
            document.getElementById("prof-cid").innerText = c.consumerId;
            document.getElementById("prof-name").innerText = c.name;
            document.getElementById("prof-meter").innerText = c.meterNo;
            document.getElementById("prof-phase").innerText = c.phase;
            document.getElementById("prof-type").innerText = c.connectionType;
            document.getElementById("prof-address").innerText = c.address || 'Not Provided';
            document.getElementById("prof-phone").innerText = c.phone || 'Not Provided';
            document.getElementById("prof-email").innerText = c.email || 'Not Provided';

            // Stats
            fetch(`/api/bills/latest?consumerId=${encodeURIComponent(c.consumerId)}`)
                .then(r => r.json())
                .then(data => {
                    document.getElementById("prof-latest-reading").innerText = `${data.latestReading.toFixed(1)} kWh`;
                });

            fetch(`/api/bills/list?search=${encodeURIComponent(c.consumerId)}`)
                .then(r => r.json())
                .then(list => {
                    document.getElementById("prof-total-bills").innerText = list.length;
                });
        });
}

function loadConsumerBills() {
    if (!currentConsumerId) return;

    fetch(`/api/bills/list?search=${encodeURIComponent(currentConsumerId)}`)
        .then(res => res.json())
        .then(list => {
            const tbody = document.getElementById("consumer-table-body");
            tbody.innerHTML = "";

            list.forEach(b => {
                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td>#${b.billId}</td>
                    <td>${b.month} ${b.year}</td>
                    <td>${b.unitsConsumed.toFixed(1)}</td>
                    <td>₹${b.netAmount.toFixed(2)}</td>
                    <td>₹${b.tax.toFixed(2)}</td>
                    <td>₹${b.totalAmount.toFixed(2)}</td>
                    <td>${b.dueDate}</td>
                    <td><span class="badge ${b.status === 'Paid' ? 'badge-paid' : 'badge-unpaid'}">${b.status}</span></td>
                    <td>
                        <button class="btn btn-primary" style="padding: 4px 8px; font-size: 0.8rem;" onclick="viewInvoiceDetails(${b.billId})">Invoice</button>
                        ${b.status === 'Unpaid' ? `<button class="btn btn-success" style="padding: 4px 8px; font-size: 0.8rem;" onclick="openPaymentModal(${b.billId}, ${b.totalAmount})">💳 Pay Now</button>` : ''}
                    </td>
                `;
                tbody.appendChild(tr);
            });
        });
}

// Payment Portal Actions
function openPaymentModal(billId, totalAmount) {
    currentSelectedBillId = billId;
    currentSelectedBillAmount = totalAmount;

    document.getElementById("payment-amount-display").innerText = `Payable Amount: ₹${totalAmount.toFixed(2)}`;
    document.getElementById("payment-modal").style.display = "flex";
}
function closePaymentModal() {
    document.getElementById("payment-modal").style.display = "none";
}

function confirmSecurePayment() {
    if (!currentSelectedBillId) return;

    fetch(`/api/bills/pay?billId=${currentSelectedBillId}`, { method: "POST" })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                alert(`Payment processed successfully for Bill Record #${currentSelectedBillId}!\nReceipt reference logged.`);
                closePaymentModal();
                loadConsumerBills();
            } else {
                alert("Payment gateway error. Please try again.");
            }
        });
}

// Help & Complaint submissions
function submitComplaint() {
    const desc = document.getElementById("comp-desc").value.trim();
    if (!desc) {
        alert("Please write a detailed explanation of the issue.");
        return;
    }
    const ticketId = "TKT" + Math.floor(1000 + Math.random() * 9000);
    alert(`Support Ticket registered successfully!\nTicket Ref ID: #${ticketId}\nOur technicians will review the issue.`);
    document.getElementById("comp-desc").value = "";
}
