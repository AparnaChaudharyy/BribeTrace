async function getJson(url) {
    const response = await fetch(url);
    if (!response.ok) throw new Error("Request failed: " + url);
    return response.json();
}

function renderBars(containerId, data, labelOverride) {
    const container = document.getElementById(containerId);
    container.replaceChildren();
    if (!data || data.length === 0) {
        container.textContent = "No reports available yet.";
        container.className = "message";
        return;
    }
    const max = Math.max(...data.map(item => Number(item.count || 0)), 1);
    data.slice(0, 12).forEach(function(item) {
        const row = document.createElement("div");
        row.className = "bar-row";
        const label = document.createElement("span");
        label.className = "bar-label";
        label.textContent = labelOverride ? labelOverride(item) : (item.label || "Not specified");
        const barArea = document.createElement("div");
        barArea.className = "bar-area";
        const bar = document.createElement("div");
        bar.className = "bar-fill";
        bar.style.width = Math.max(2, Number(item.count) / max * 100) + "%";
        barArea.appendChild(bar);
        const count = document.createElement("strong");
        count.className = "bar-count";
        count.textContent = item.count;
        row.append(label, barArea, count);
        container.appendChild(row);
    });
    container.className = "bar-chart";
}

function renderAmountBars(containerId, data) {
    const amountData = [
        {label:"Not stated", count:data.noAmount},
        {label:"₹0", count:data.zeroOrLess},
        {label:"Up to ₹5,000", count:data.upTo5000},
        {label:"₹5,001–₹25,000", count:data["5001To25000"]},
        {label:"Above ₹25,000", count:data.above25000}
    ];
    renderBars(containerId, amountData);
}

async function loadDashboard() {
    try {
        const [stats, sectors, types, locations, months, amounts] = await Promise.all([
            getJson("/api/reports/stats"),
            getJson("/api/reports/by-sector"),
            getJson("/api/reports/by-type"),
            getJson("/api/reports/by-location"),
            getJson("/api/reports/by-month"),
            getJson("/api/reports/amount-summary")
        ]);
        document.getElementById("totalReports").textContent = stats.totalReports;
        document.getElementById("topSector").textContent = sectors.length ? sectors[0].label : "No data yet";
        document.getElementById("topType").textContent = types.length ? types[0].label : "No data yet";
        renderBars("sectorResults", sectors);
        renderBars("typeResults", types);
        renderBars("locationResults", locations);
        renderBars("monthResults", months, item => item.label);
        renderAmountBars("amountResults", amounts);
    } catch (error) {
        console.error(error);
        document.querySelectorAll(".bar-chart, #sectorResults, #typeResults, #locationResults, #monthResults, #amountResults").forEach(el => {
            el.textContent = "Unable to load dashboard data. Check that BribeTrace and the database are running.";
            el.className = "message error";
        });
    }
}
loadDashboard();
