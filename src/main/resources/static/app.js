const statusNodePosition = document.getElementById("status-node-position");
const statusNodeRemove = document.getElementById("status-node-remove");
const statusPlan = document.getElementById("status-plan");
const activityLog = document.getElementById("activity-log");

function numericValue(id) {
    return Number(document.getElementById(id).value);
}

function textValue(id) {
    return document.getElementById(id).value.trim();
}

function appendLog(title, payload, isError = false) {
    const entry = document.createElement("article");
    entry.className = isError ? "log-entry error" : "log-entry";

    const now = new Date().toLocaleTimeString("tr-TR", { hour: "2-digit", minute: "2-digit", second: "2-digit" });
    entry.innerHTML = `
        <header>
            <strong>${title}</strong>
            <span>${now}</span>
        </header>
        <pre>${JSON.stringify(payload, null, 2)}</pre>
    `;

    activityLog.prepend(entry);
    while (activityLog.children.length > 8) {
        activityLog.removeChild(activityLog.lastChild);
    }
}

async function sendPayload(endpoint, title, payload) {
    const response = await fetch(endpoint, {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(payload)
    });

    const result = await response.json();
    if (!response.ok) {
        throw new Error(result.message || "İstek başarısız oldu.");
    }

    appendLog(title, payload);
    refreshStatus();
}

async function refreshStatus() {
    const response = await fetch("/api/status");
    const status = await response.json();
    statusNodePosition.textContent = status.nodePositionUpdate;
    statusNodeRemove.textContent = status.nodeRemove;
    statusPlan.textContent = status.planUpdate;
}

document.getElementById("node-position-form").addEventListener("submit", async event => {
    event.preventDefault();

    const payload = {
        id: textValue("node-position-id"),
        position: {
            latitude: numericValue("node-position-lat"),
            longitude: numericValue("node-position-lon"),
            altitude: numericValue("node-position-alt")
        },
        nodeType: textValue("node-position-type")
    };

    const app6SymbolCode = textValue("node-position-app6");
    if (app6SymbolCode) {
        payload.app6SymbolCode = app6SymbolCode;
    }

    try {
        await sendPayload("/api/publish/node-position", "NodeGeoPosition yayınlandı", payload);
    } catch (error) {
        appendLog("NodeGeoPosition hatası", { message: error.message }, true);
    }
});

document.getElementById("node-remove-form").addEventListener("submit", async event => {
    event.preventDefault();

    const payload = {
        id: textValue("node-remove-id"),
        position: {
            latitude: numericValue("node-remove-lat"),
            longitude: numericValue("node-remove-lon"),
            altitude: numericValue("node-remove-alt")
        },
        nodeType: textValue("node-remove-type")
    };

    try {
        await sendPayload("/api/publish/node-remove", "NodeRemove yayınlandı", payload);
    } catch (error) {
        appendLog("NodeRemove hatası", { message: error.message }, true);
    }
});

document.getElementById("plan-form").addEventListener("submit", async event => {
    event.preventDefault();

    try {
        const waypointList = JSON.parse(textValue("plan-waypoints"));
        if (!Array.isArray(waypointList)) {
            throw new Error("Waypoint list bir JSON dizisi olmalıdır.");
        }

        const payload = {
            id: textValue("plan-id"),
            colorType: numericValue("plan-color"),
            waypointList
        };

        await sendPayload("/api/publish/plan", "Plan yayınlandı", payload);
    } catch (error) {
        appendLog("Plan hatası", { message: error.message }, true);
    }
});

document.getElementById("position-form").addEventListener("submit", async event => {
    event.preventDefault();

    const payload = {
        latitude: numericValue("position-lat"),
        longitude: numericValue("position-lon"),
        altitude: numericValue("position-alt")
    };

    try {
        await sendPayload("/api/publish/position", "Position yayınlandı", payload);
    } catch (error) {
        appendLog("Position hatası", { message: error.message }, true);
    }
});

refreshStatus();
setInterval(refreshStatus, 3000);