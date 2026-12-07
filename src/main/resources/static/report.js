const reportForm = document.getElementById("reportForm");
const evidenceInput = document.getElementById("evidenceFiles");
const preview = document.getElementById("evidencePreview");
const statusElement = document.getElementById("formStatus");
const submitButton = document.getElementById("submitButton");
const maxFileSize = 20 * 1024 * 1024;
const allowedExtensions = ["jpg","jpeg","png","webp","mp3","wav","m4a","mp4","webm","mov"];
let selectedFiles = [];

evidenceInput.addEventListener("change", function () {
    const newFiles = Array.from(evidenceInput.files);
    selectedFiles = newFiles.slice(0, 3);
    if (newFiles.length > 3) alert("You can attach up to 3 evidence files.");
    if (selectedFiles.some(file => file.size > maxFileSize)) {
        alert("Each evidence file must be 20 MB or smaller.");
        selectedFiles = selectedFiles.filter(file => file.size <= maxFileSize);
    }
    renderPreview();
});

function renderPreview() {
    preview.replaceChildren();
    selectedFiles.forEach(function(file, index) {
        const item = document.createElement("div");
        item.className = "evidence-item";
        const details = document.createElement("div");
        details.innerHTML = "<strong></strong><small></small>";
        details.querySelector("strong").textContent = file.name;
        details.querySelector("small").textContent = (file.size / 1024 / 1024).toFixed(2) + " MB";
        const remove = document.createElement("button");
        remove.type = "button";
        remove.textContent = "Remove";
        remove.addEventListener("click", function() {
            selectedFiles.splice(index, 1);
            renderPreview();
        });
        item.append(details, remove);
        preview.appendChild(item);
    });
}

reportForm.addEventListener("submit", async function(event) {
    event.preventDefault();
    statusElement.textContent = "Submitting report...";
    submitButton.disabled = true;

    const report = {
        sector: document.getElementById("sector").value,
        bribeType: document.getElementById("bribeType").value,
        location: document.getElementById("location").value.trim(),
        amount: document.getElementById("amount").value || null,
        incidentDate: document.getElementById("incidentDate").value,
        description: document.getElementById("description").value.trim(),
        anonymous: document.getElementById("anonymous").checked
    };

    try {
        const reportResponse = await fetch("/api/reports", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(report)
        });
        if (!reportResponse.ok) throw new Error("Report submission failed.");
        const savedReport = await reportResponse.json();

        if (selectedFiles.length > 0) {
            const formData = new FormData();
            selectedFiles.forEach(file => formData.append("files", file));
            const evidenceResponse = await fetch("/api/reports/" + savedReport.id + "/evidence", {
                method: "POST", body: formData
            });
            if (!evidenceResponse.ok) {
                const message = await evidenceResponse.text();
                throw new Error("Report was saved, but evidence upload failed. " + message);
            }
        }

        statusElement.textContent = "Report and selected evidence submitted successfully. Report ID: " + savedReport.id;
        reportForm.reset();
        selectedFiles = [];
        renderPreview();
    } catch (error) {
        console.error(error);
        statusElement.textContent = error.message || "Something went wrong. Please try again.";
    } finally {
        submitButton.disabled = false;
    }
});
