const $ = (id) => document.getElementById(id);
let accounts = [];
let historyPage = 0;
let historyTotalPages = 0;
let toastTimer;

async function api(path, options = {}) {
  const response = await fetch(path, options);
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.message || `Request failed (${response.status})`);
  return data;
}

function amountInCents(value) {
  const amount = Number(value);
  if (!Number.isFinite(amount) || amount <= 0) throw new Error("Enter an amount greater than zero.");
  const cents = Math.round(amount * 100);
  if (!Number.isSafeInteger(cents) || cents <= 0) throw new Error("That amount is too large.");
  return cents;
}

function formatMoney(cents, currency) {
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(cents / 100);
  } catch {
    return `${currency} ${(cents / 100).toFixed(2)}`;
  }
}

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char]);
}

function showToast(message, error = false) {
  const toast = $("toast");
  toast.textContent = message;
  toast.classList.toggle("error", error);
  toast.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove("show"), 3200);
}

function initials(name) {
  return name.trim().split(/\s+/).slice(0, 2).map((part) => part[0] || "").join("").toUpperCase() || "A";
}

function renderAccounts() {
  $("accountCount").textContent = accounts.length;
  const grouped = new Map();
  for (const account of accounts) grouped.set(account.currency, (grouped.get(account.currency) || 0) + account.balanceCents);
  $("balanceSummary").innerHTML = grouped.size
    ? [...grouped.entries()].map(([currency, cents]) => `<div class="currency-total"><strong>${escapeHtml(formatMoney(cents, currency))}</strong><span>${escapeHtml(currency)}</span></div>`).join("")
    : '<span class="muted">No balances yet</span>';

  const grid = $("accountsGrid");
  if (!accounts.length) {
    grid.innerHTML = '<div class="empty-card"><h3>No accounts yet</h3><p>Create an account to get started.</p><button class="button button-primary" id="emptyCreateButton">Create account</button></div>';
    $("emptyCreateButton").addEventListener("click", () => $("accountDialog").showModal());
  } else {
    grid.innerHTML = accounts.map((account) => `<article class="account-card">
      <div class="account-head"><span class="account-avatar">${escapeHtml(initials(account.ownerName))}</span><span class="currency-tag">${escapeHtml(account.currency)}</span></div>
      <h3 class="account-name">${escapeHtml(account.ownerName)}</h3>
      <div class="account-id">${escapeHtml(account.id)}</div>
      <div class="account-balance">${escapeHtml(formatMoney(account.balanceCents, account.currency))}</div>
      <div class="balance-label">AVAILABLE BALANCE</div>
    </article>`).join("");
  }

  for (const id of ["depositAccount", "withdrawAccount", "historyAccount", "transferFrom", "transferTo"]) {
    const select = $(id);
    const previous = select.value;
    const placeholder = ["depositAccount", "withdrawAccount"].includes(id) ? "Select an account" : id === "historyAccount" ? "Choose history" : id === "transferFrom" ? "Select source" : "Select destination";
    select.innerHTML = `<option value="">${placeholder}</option>` + accounts.map((account) => `<option value="${escapeHtml(account.id)}">${escapeHtml(account.ownerName)} · ${escapeHtml(account.currency)} · ${escapeHtml(formatMoney(account.balanceCents, account.currency))}</option>`).join("");
    if (accounts.some((account) => account.id === previous)) select.value = previous;
    else if (id === "historyAccount" && accounts.length) select.value = accounts[0].id;
  }
}

async function loadHistory(page = historyPage) {
  historyPage = page;
  const accountId = $("historyAccount").value;
  const list = $("historyList");
  if (!accountId) {
    historyTotalPages = 0;
    list.innerHTML = '<div class="history-empty">Choose an account to view its activity.</div>';
    updateHistoryPager();
    return;
  }
  try {
    const params = new URLSearchParams({ page: String(page), size: "10" });
    if ($("historyType").value) params.set("type", $("historyType").value);
    const result = await api(`/api/accounts/${encodeURIComponent(accountId)}/history?${params}`);
    historyPage = result.page;
    historyTotalPages = result.totalPages;
    if (!result.items.length) {
      list.innerHTML = '<div class="history-empty">No matching activity for this account.</div>';
      updateHistoryPager();
      return;
    }
    list.innerHTML = result.items.map((item) => {
      const credit = item.direction === "CREDIT";
      const label = item.type === "DEPOSIT" ? "Deposit" : item.type === "WITHDRAWAL" ? "Withdrawal" : "Transfer";
      const other = item.counterpartyAccountId
        ? `Account ${item.counterpartyAccountId.slice(0, 8)}…`
        : item.type === "WITHDRAWAL" ? "Payout clearing" : "Deposit clearing";
      const time = new Date(item.createdAt).toLocaleString(undefined, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" });
      return `<article class="history-row">
        <div class="history-main"><span class="history-symbol ${credit ? "credit" : "debit"}">${credit ? "+" : "−"}</span><div><div class="history-type">${label}</div><div class="history-direction">${item.direction.toLowerCase()}</div></div></div>
        <div class="history-counterparty">${escapeHtml(other)}</div>
        <div class="history-time">${escapeHtml(time)}</div>
        <div class="history-amount ${credit ? "credit" : "debit"}">${credit ? "+" : "−"}${escapeHtml(formatMoney(item.amountCents, item.currency))}</div>
      </article>`;
    }).join("");
    updateHistoryPager();
  } catch (error) {
    list.innerHTML = `<div class="history-empty">${escapeHtml(error.message)}</div>`;
    updateHistoryPager();
  }
}

function updateHistoryPager() {
  $("historyPageLabel").textContent = `Page ${historyPage + 1}${historyTotalPages ? ` of ${historyTotalPages}` : ""}`;
  $("historyPrev").disabled = historyPage <= 0;
  $("historyNext").disabled = historyTotalPages === 0 || historyPage + 1 >= historyTotalPages;
}
async function loadAccounts() {
  try {
    accounts = await api("/api/accounts");
    $("connectionLabel").textContent = "Connected";
    $("connectionLabel").classList.remove("offline");
    renderAccounts();
    await loadHistory();
  } catch (error) {
    $("connectionLabel").textContent = "API offline";
    $("connectionLabel").classList.add("offline");
    $("accountsGrid").innerHTML = `<div class="empty-card"><h3>Couldn’t load accounts</h3><p>${escapeHtml(error.message)}. Check that the app is running, then refresh.</p></div>`;
    showToast(error.message, true);
  }
}

$("openAccountDialog").addEventListener("click", () => $("accountDialog").showModal());
$("closeAccountDialog").addEventListener("click", () => $("accountDialog").close());
$("cancelAccountDialog").addEventListener("click", () => $("accountDialog").close());
$("refreshAccounts").addEventListener("click", loadAccounts);
$("historyAccount").addEventListener("change", () => loadHistory(0));
$("historyType").addEventListener("change", () => loadHistory(0));
$("historyPrev").addEventListener("click", () => loadHistory(Math.max(0, historyPage - 1)));
$("historyNext").addEventListener("click", () => loadHistory(historyPage + 1));
$("reconcileButton").addEventListener("click", async () => {
  const button = $("reconcileButton");
  const resultBox = $("reconciliationResult");
  button.disabled = true;
  button.textContent = "Checking…";
  try {
    const result = await api("/api/reconciliation");
    resultBox.hidden = false;
    resultBox.classList.toggle("has-issues", !result.healthy);
    resultBox.textContent = result.healthy
      ? `Ledger balanced: ${result.balancedTransactions} transactions checked across ${result.accountsChecked} accounts.`
      : `Found ${result.issues.length} issue(s): ${result.issues.map((issue) => issue.message).join(" ")}`;
  } catch (error) { showToast(error.message, true); }
  finally { button.disabled = false; button.textContent = "Check ledger"; }
});
$("accountForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    await api("/api/accounts", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ ownerName: $("ownerName").value.trim(), currency: $("currency").value })
    });
    $("accountDialog").close();
    $("accountForm").reset();
    historyPage = 0;
    await loadAccounts();
    showToast("Account created.");
  } catch (error) { showToast(error.message, true); }
});

$("depositForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    const accountId = $("depositAccount").value;
    const cents = amountInCents($("depositAmount").value);
    const result = await api("/api/deposits", {
      method: "POST",
      headers: { "Content-Type": "application/json", "Idempotency-Key": crypto.randomUUID() },
      body: JSON.stringify({ accountId, amountCents: cents })
    });
    $("depositForm").reset();
    historyPage = 0;
    await loadAccounts();
    showToast(`Deposit recorded: ${formatMoney(result.amountCents, result.currency)}.`);
  } catch (error) { showToast(error.message, true); }
});


$("withdrawForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    const accountId = $("withdrawAccount").value;
    const account = accounts.find((item) => item.id === accountId);
    if (!account) throw new Error("Choose an account.");
    const amountCents = amountInCents($("withdrawAmount").value);
    if (amountCents > account.balanceCents) throw new Error("That withdrawal exceeds the account balance.");
    const result = await api("/api/withdrawals", {
      method: "POST",
      headers: { "Content-Type": "application/json", "Idempotency-Key": crypto.randomUUID() },
      body: JSON.stringify({ accountId, amountCents })
    });
    $("withdrawForm").reset();
    historyPage = 0;
    await loadAccounts();
    showToast(`Withdrawal recorded: ${formatMoney(result.amountCents, result.currency)}.`);
  } catch (error) { showToast(error.message, true); }
});
$("transferForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    const fromAccountId = $("transferFrom").value;
    const toAccountId = $("transferTo").value;
    const from = accounts.find((account) => account.id === fromAccountId);
    const to = accounts.find((account) => account.id === toAccountId);
    if (!from || !to) throw new Error("Choose both accounts.");
    if (fromAccountId === toAccountId) throw new Error("Choose two different accounts.");
    if (from.currency !== to.currency) throw new Error("Both accounts need to use the same currency.");
    const amountCents = amountInCents($("transferAmount").value);
    const result = await api("/api/transfers", {
      method: "POST",
      headers: { "Content-Type": "application/json", "Idempotency-Key": crypto.randomUUID() },
      body: JSON.stringify({ fromAccountId, toAccountId, amountCents })
    });
    $("transferForm").reset();
    historyPage = 0;
    await loadAccounts();
    showToast(`Transfer sent: ${formatMoney(result.amountCents, result.currency)}.`);
  } catch (error) { showToast(error.message, true); }
});

loadAccounts();







