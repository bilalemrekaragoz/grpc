const statusNodePosition = document.getElementById("status-node-position");
const statusNodeRemove = document.getElementById("status-node-remove");
const statusPlan = document.getElementById("status-plan");
const activityLog = document.getElementById("activity-log");
const waypointListElement = document.getElementById("waypoint-list");
const waypointEmptyState = document.getElementById("waypoint-empty-state");
const waypointTypeField = document.getElementById("waypoint-type");

const planWaypoints = [
    {
        position: {
            latitude: 39.92077,
            longitude: 32.85411,
            altitude: 1000
        },
        type: "WAYPOINT",
        radius: 0
    },
    {
        position: {
            latitude: 39.93077,
            longitude: 32.86411,
            altitude: 1200
        },
        type: "LOITER",
        radius: 150
    }
];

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

function setWaypointDefaults() {
    document.getElementById("waypoint-lat").value = "39.920770";
    document.getElementById("waypoint-lon").value = "32.854110";
    document.getElementById("waypoint-alt").value = "1000";
    waypointTypeField.value = "WAYPOINT";
    document.getElementById("waypoint-radius").value = "0";
}

function waypointPayloadFromInputs() {
    return {
        position: {
            latitude: numericValue("waypoint-lat"),
            longitude: numericValue("waypoint-lon"),
            altitude: numericValue("waypoint-alt")
        },
        type: textValue("waypoint-type"),
        radius: numericValue("waypoint-radius")
    };
}

function renderWaypointList() {
    waypointListElement.innerHTML = "";
    waypointEmptyState.style.display = planWaypoints.length === 0 ? "block" : "none";

    planWaypoints.forEach((waypoint, index) => {
        const card = document.createElement("article");
        card.className = "waypoint-card";
        card.innerHTML = `
            <div class="waypoint-card-head">
                <div>
                    <strong>${index + 1}. ${waypoint.type}</strong>
                    <span>Radius: ${waypoint.radius}</span>
                </div>
                <button type="button" class="waypoint-remove-button" data-index="${index}">Cikar</button>
            </div>
            <div class="waypoint-card-grid">
                <span>Lat: ${waypoint.position.latitude}</span>
                <span>Lon: ${waypoint.position.longitude}</span>
                <span>Alt: ${waypoint.position.altitude}</span>
            </div>
        `;
        waypointListElement.appendChild(card);
    });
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
        id: textValue("node-remove-id")
    };

    try {
        await sendPayload("/api/publish/node-remove", "NodeRemove yayınlandı", payload);
    } catch (error) {
        appendLog("NodeRemove hatası", { message: error.message }, true);
    }
});

document.getElementById("add-waypoint-button").addEventListener("click", () => {
    const waypoint = waypointPayloadFromInputs();
    planWaypoints.push(waypoint);
    renderWaypointList();
    setWaypointDefaults();
});

waypointListElement.addEventListener("click", event => {
    const removeButton = event.target.closest(".waypoint-remove-button");
    if (!removeButton) {
        return;
    }

    const index = Number(removeButton.dataset.index);
    if (Number.isNaN(index)) {
        return;
    }

    planWaypoints.splice(index, 1);
    renderWaypointList();
});

document.getElementById("plan-form").addEventListener("submit", async event => {
    event.preventDefault();

    try {
        if (planWaypoints.length === 0) {
            throw new Error("Plan gondermeden once en az bir waypoint eklemelisin.");
        }

        const payload = {
            id: textValue("plan-id"),
            colorType: numericValue("plan-color"),
            waypointList: planWaypoints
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

renderWaypointList();
refreshStatus();
setInterval(refreshStatus, 3000);