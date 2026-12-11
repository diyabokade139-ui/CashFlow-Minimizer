

const API_BASE = "http://localhost:8080/api";

let friends = [];
let expenses = [];
let balances = [];
let settlements = [];

async function apiRequest(endpoint, options = {}) {
    const response = await fetch(`${API_BASE}${endpoint}`, {
        ...options,
        headers: {
            "Content-Type": "application/json",
            ...options.headers
        }
    });

    const data = await response.json();

    if (!response.ok) {
        throw new Error(data.error || `Request failed: ${response.status}`);
    }

    return data;
}

function showError(error) {
    console.error(error);
    alert(error.message || "Something went wrong.");
}

async function loadFriends() {
    friends = await apiRequest("/friends");
    renderFriends();
}

async function loadExpenses() {
    expenses = await apiRequest("/expenses");
    renderExpenses();
    updateDashboard();
}

async function loadBalances() {
    balances = await apiRequest("/balances");
    renderBalances();
}

function renderFriends() {
    const list = document.getElementById("friendList");
    const paidBy = document.getElementById("paidBy");
    const participants = document.getElementById("participants");

    list.innerHTML = "";
    paidBy.innerHTML = '<option value="">Select friend</option>';
    participants.innerHTML = "";

    friends.forEach(friend => {
        const id = friend.friendId ?? friend.id;

        const li = document.createElement("li");
        li.textContent = friend.name;
        list.appendChild(li);

        const option = document.createElement("option");
        option.value = id;
        option.textContent = friend.name;
        paidBy.appendChild(option);

        const label = document.createElement("label");
        const checkbox = document.createElement("input");

        checkbox.type = "checkbox";
        checkbox.value = id;
        checkbox.name = "participant";

        label.append(checkbox, document.createTextNode(friend.name));
        participants.appendChild(label);
    });

    updateDashboard();
}

function renderExpenses() {
    const container = document.getElementById("expenseList");
    container.innerHTML = "";

    expenses.forEach(expense => {
        const card = document.createElement("div");
        card.className = "data-card";

        const description = document.createElement("strong");
        description.textContent = expense.description;

        const amount = document.createElement("p");
        amount.textContent =
            `Amount: ₹${Number(expense.amount).toFixed(2)}`;

        card.append(description, amount);
        container.appendChild(card);
    });
}

function renderBalances() {
    const container = document.getElementById("balanceList");
    container.innerHTML = "";

    balances.forEach(balance => {
        const card = document.createElement("div");
        card.className = "data-card";

        const name = balance.name ?? balance.friendName ?? "Friend";
        const amount = Number(balance.balance ?? 0);

        card.textContent =
            `${name}: ${amount >= 0 ? "Gets back" : "Owes"} ₹${Math.abs(amount).toFixed(2)}`;

        container.appendChild(card);
    });
}

function updateDashboard() {
    document.getElementById("totalFriends").textContent = friends.length;

    const total = expenses.reduce(
        (sum, expense) => sum + Number(expense.amount), 0
    );

    document.getElementById("totalExpenses").textContent =
        `₹${total.toFixed(2)}`;

    document.getElementById("totalTransactions").textContent =
        expenses.length;
}

function renderCustomShares() {
    const container = document.getElementById("customShareInputs");
    container.innerHTML = "";

    const selected = [
        ...document.querySelectorAll('input[name="participant"]:checked')
    ];

    selected.forEach(input => {
        const friend = friends.find(
            f => Number(f.friendId ?? f.id) === Number(input.value)
        );

        if (!friend) return;

        const label = document.createElement("label");
        label.textContent = `${friend.name}'s share (₹)`;

        const amount = document.createElement("input");
        amount.type = "number";
        amount.min = "0.01";
        amount.step = "0.01";
        amount.required = true;
        amount.placeholder = "Enter amount";
        amount.dataset.friendId = input.value;
        amount.className = "custom-share";

        amount.addEventListener("input", updateShareTotal);

        label.appendChild(amount);
        container.appendChild(label);
    });

    updateShareTotal();
}

function updateShareTotal() {
    const inputs = [...document.querySelectorAll(".custom-share")];

    const total = inputs.reduce(
        (sum, input) => sum + (Number(input.value) || 0), 0
    );

    document.getElementById("shareTotal").textContent =
        `Allocated: ₹${total.toFixed(2)}`;
}

document.getElementById("friendForm").addEventListener("submit", async event => {
    event.preventDefault();

    const name = document.getElementById("friendName").value.trim();

    if (!name) return;

    try {
        await apiRequest("/friends", {
            method: "POST",
            body: JSON.stringify({ name })
        });

        document.getElementById("friendName").value = "";
        await loadFriends();

    } catch (error) {
        showError(error);
    }
});

document.getElementById("splitType").addEventListener("change", event => {
    const section = document.getElementById("customSplitSection");

    section.hidden = event.target.value !== "custom";

    if (event.target.value === "custom") {
        renderCustomShares();
    }
});

document.getElementById("participants").addEventListener("change", () => {
    if (document.getElementById("splitType").value === "custom") {
        renderCustomShares();
    }
});

document.getElementById("expenseForm").addEventListener("submit", async event => {
    event.preventDefault();

    const description = document.getElementById("description").value.trim();
    const amountText = document.getElementById("amount").value;
    const amount = Number(amountText);
    const paidBy = Number(document.getElementById("paidBy").value);
    const splitType = document.getElementById("splitType").value;

    const selected = [
        ...document.querySelectorAll('input[name="participant"]:checked')
    ];

    const participantIds = selected.map(input => Number(input.value));

    if (!description || !Number.isFinite(amount) ||
        amount <= 0 || !paidBy || participantIds.length === 0) {
        alert("Enter valid bill details and select participants.");
        return;
    }

    const payload = {
        description,
        amount,
        paidBy,
        splitType
    };

    if (splitType === "equal") {
        payload.participantIds = participantIds;
    } else {
        const inputs = [...document.querySelectorAll(".custom-share")];

        if (inputs.length !== participantIds.length ||
            inputs.some(input => !input.value.trim() ||
                !Number.isFinite(Number(input.value)) ||
                Number(input.value) <= 0 ||
                !/^\d+(\.\d{1,2})?$/.test(input.value.trim()))) {
            alert("Enter a valid share for every selected participant.");
            return;
        }

        const participantShares = inputs.map(input => ({
            friendId: Number(input.dataset.friendId),
            amount: input.value.trim()
        }));

        const allocated = participantShares.reduce(
            (sum, item) => sum + Math.round(Number(item.amount) * 100), 0
        );

        if (allocated !== Math.round(amount * 100)) {
            alert("The total of individual shares must equal the bill amount.");
            return;
        }

        payload.participantShares = participantShares;
    }

    try {
        await apiRequest("/expenses", {
            method: "POST",
            body: JSON.stringify(payload)
        });

        document.getElementById("expenseForm").reset();
        document.getElementById("customSplitSection").hidden = true;
        document.getElementById("customShareInputs").innerHTML = "";
        document.getElementById("shareTotal").textContent = "Allocated: ₹0.00";

        await Promise.all([
            loadExpenses(),
            loadBalances()
        ]);

        alert("Expense added successfully!");

    } catch (error) {
        showError(error);
    }
});

document.getElementById("settlementButton").addEventListener("click", async () => {
    try {
        settlements = await apiRequest("/settlements", {
            method: "POST",
            body: JSON.stringify({})
        });

        const container = document.getElementById("settlementList");
        container.innerHTML = "";

        settlements.forEach(item => {
            const card = document.createElement("div");
            card.className = "data-card";

            card.textContent =
                `${item.from} pays ${item.to} ₹${Number(item.amount).toFixed(2)}`;

            container.appendChild(card);
        });

        if (settlements.length === 0) {
            container.textContent = "No settlements required.";
        }

    } catch (error) {
        showError(error);
    }
    
});

async function initializeApp() {
    try {
        await loadFriends();
        await loadExpenses();
        await loadBalances();
    } catch (error) {
        showError(error);
    }
}

initializeApp();
