const feedback = document.getElementById("feedback");

document.querySelectorAll(".primary-nav a, .mobile-nav a").forEach(link => {
    link.addEventListener("click", () => {
        const target = link.getAttribute("href");
        document.querySelectorAll(".primary-nav a, .mobile-nav a").forEach(item => {
            item.classList.toggle("active", item.getAttribute("href") === target);
        });
    });
});

function showFeedback(message, success) {
    feedback.textContent = message;
    feedback.className = success ? "notice success" : "notice error";
    feedback.hidden = false;
}

async function requestJson(url, options = {}) {
    const response = await fetch(url, {
        ...options,
        headers: { "Content-Type": "application/json", ...(options.headers || {}) }
    });
    const text = await response.text();
    let body;
    try {
        body = text ? JSON.parse(text) : {};
    } catch {
        body = { message: text };
    }
    if (!response.ok) {
        throw new Error(body.message || `Request failed (${response.status})`);
    }
    return body;
}

document.querySelectorAll("form[data-bank-operation]").forEach(form => {
    form.addEventListener("submit", async event => {
        event.preventDefault();
        const values = Object.fromEntries(new FormData(form).entries());
        const button = form.querySelector("button[type=submit]");
        if (button) {
            button.disabled = true;
            button.setAttribute("aria-busy", "true");
        }

        try {
            let result;
            switch (form.dataset.bankOperation) {
                case "create-account":
                    result = await requestJson("/api/accounts", {
                        method: "POST",
                        body: JSON.stringify({
                            ownerName: values.ownerName,
                            pinCode: values.pinCode,
                            initialBalance: values.initialBalance,
                            currency: values.currency
                        })
                    });
                    form.reset();
                    showFeedback(`${result.message}. Account number: ${result.accountNumber}`, true);
                    break;
                case "deposit":
                    result = await requestJson(`/api/accounts/${encodeURIComponent(values.accountNumber)}/deposits`, {
                        method: "POST", body: JSON.stringify({ amount: values.amount })
                    });
                    showFeedback(result.message, true);
                    form.reset();
                    break;
                case "withdraw":
                    result = await requestJson(`/api/accounts/${encodeURIComponent(values.accountNumber)}/withdrawals`, {
                        method: "POST", body: JSON.stringify({ pinCode: values.pinCode, amount: values.amount })
                    });
                    showFeedback(result.message, true);
                    form.reset();
                    break;
                case "transfer":
                    result = await requestJson("/api/transfers", {
                        method: "POST",
                        body: JSON.stringify({
                            senderNumber: values.senderNumber,
                            receiverNumber: values.receiverNumber,
                            pinCode: values.pinCode,
                            amount: values.amount
                        })
                    });
                    showFeedback(result.message, true);
                    form.reset();
                    break;
                case "statement": {
                    const accountNumber = values.accountNumber;
                    result = await requestJson(`/api/accounts/${encodeURIComponent(accountNumber)}/transactions`, {
                        method: "GET", headers: {}
                    });
                    document.getElementById("statementTitle").textContent = `Transaction history · ${result.accountNumber}`;
                    const rows = document.getElementById("transactionRows");
                    rows.replaceChildren();
                    result.transactions.forEach(transaction => {
                        const row = document.createElement("tr");
                        [transaction.type, transaction.amount, transaction.senderAccountNumber || "—",
                            transaction.receiverAccountNumber || "—", transaction.timestamp]
                            .forEach(value => {
                                const cell = document.createElement("td");
                                cell.textContent = value;
                                row.appendChild(cell);
                            });
                        rows.appendChild(row);
                    });
                    document.getElementById("statementResults").hidden = false;
                    showFeedback(`Loaded ${result.transactions.length} transaction(s).`, true);
                    break;
                }
                case "analytics":
                    result = await requestJson(`/api/analytics?currency=${encodeURIComponent(values.currency)}`, {
                        method: "GET", headers: {}
                    });
                    const analytics = document.getElementById("analyticsResult");
                    analytics.textContent = `Total balance in ${result.currency}: ${result.totalBalance} | Total transfers: ${result.transferCount}`;
                    analytics.hidden = false;
                    showFeedback("Analytics loaded.", true);
                    break;
            }
        } catch (error) {
            showFeedback(error.message, false);
        } finally {
            if (button) {
                button.disabled = false;
                button.removeAttribute("aria-busy");
            }
        }
    });
});

const askAiButton = document.getElementById("askAiButton");
const aiQuestion = document.getElementById("aiQuestion");
const aiResponse = document.getElementById("aiResponse");

askAiButton.addEventListener("click", async () => {
    const question = aiQuestion.value.trim();

    if (!question) {
        aiResponse.textContent = "Please enter a question first.";
        aiQuestion.focus();
        return;
    }

    askAiButton.disabled = true;
    askAiButton.textContent = "Thinking...";
    aiResponse.textContent = "Preparing your answer...";

    try {
        const response = await fetch("/api/ai/ask", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ question })
        });

        const answer = await response.text();
        if (!response.ok) {
            throw new Error(answer || `HTTP error: ${response.status}`);
        }
        aiResponse.textContent = answer;
    } catch (error) {
        aiResponse.textContent = "Unable to get a response: " + error.message;
    } finally {
        askAiButton.disabled = false;
        askAiButton.innerHTML = 'Ask assistant <span>→</span>';
    }
});

aiQuestion.addEventListener("keydown", event => {
    if ((event.ctrlKey || event.metaKey) && event.key === "Enter") {
        askAiButton.click();
    }
});
