let leaveApplyModal;

document.addEventListener("DOMContentLoaded", () => {
    const modalEl = document.getElementById("leaveApplyModal");
	loadLeaveTypes();
    if (modalEl) {
        leaveApplyModal = new bootstrap.Modal(modalEl);
    }

    const startInput = document.getElementById("leaveStartAt");
    const endInput = document.getElementById("leaveEndAt");
    const form = document.getElementById("leaveApplyForm");

    if (startInput && endInput) {
        startInput.addEventListener("change", triggerAutoCalculate);
        endInput.addEventListener("change", triggerAutoCalculate);
    }

    if (form) {
        form.addEventListener("submit", handleLeaveSubmit);
    }

    loadMyLeaves();
});

function openLeaveModal() {
    const form = document.getElementById("leaveApplyForm");
    form.reset();
    form.classList.remove("was-validated");
    document.getElementById("calculatedHoursText").textContent = "請先選擇起訖時間";
    document.getElementById("calculatedDetailNote").textContent = "系統將依您的班別自動扣除午休與非工作日";
    leaveApplyModal.show();
}

async function triggerAutoCalculate() {
    const startVal = document.getElementById("leaveStartAt").value;
    const endVal = document.getElementById("leaveEndAt").value;
    const hoursText = document.getElementById("calculatedHoursText");
    const noteText = document.getElementById("calculatedDetailNote");

    if (!startVal || !endVal) {
        hoursText.textContent = "請先選擇起訖時間";
        return;
    }

    try {
        hoursText.textContent = "試算中...";
        const url = `/api/attendance/leaves/calculate?startAt=${encodeURIComponent(startVal)}&endAt=${encodeURIComponent(endVal)}`;
        const res = await HrmsCommon.apiFetch(url);
        hoursText.textContent = `${res.data.calculatedHoursDisplay} (${res.data.calculatedMinutes} 分鐘)`;
        noteText.textContent = res.data.detailNote || "";
    } catch (err) {
        hoursText.textContent = "無法試算";
        noteText.textContent = err.message;
    }
}

async function handleLeaveSubmit(e) {
    e.preventDefault();
    const form = e.target;
    form.classList.add("was-validated");
    if (!form.checkValidity()) return;

    const submitBtn = document.getElementById("leaveSubmitBtn");
    submitBtn.disabled = true;

    try {
        const payload = {
            leaveTypeId: Number(document.getElementById("leaveTypeSelect").value),
            startAt: document.getElementById("leaveStartAt").value,
            endAt: document.getElementById("leaveEndAt").value,
            reason: document.getElementById("leaveReason").value.trim()
        };

        const res = await HrmsCommon.apiFetch("/api/attendance/leaves", {
            method: "POST",
            body: JSON.stringify(payload)
        });

        HrmsCommon.showToast(res.message || "請假申請已送出");
        leaveApplyModal.hide();
        await loadMyLeaves();
    } catch (err) {
        HrmsCommon.showToast(err.message || "請假申請失敗", "danger");
    } finally {
        submitBtn.disabled = false;
    }
}

function getLeaveStatusBadge(status) {
    switch (status) {
        case "APPROVED": return "badge badge-soft-success";
        case "PENDING": return "badge badge-soft-warning";
        case "REJECTED": return "badge badge-soft-danger";
        case "CANCELLED": return "badge badge-soft-neutral";
        default: return "badge badge-soft-info";
    }
}

async function loadMyLeaves() {
    const tbody = document.getElementById("myLeavesTableBody");
    tbody.innerHTML = `<tr><td colspan="8" class="text-center text-muted py-4">資料載入中...</td></tr>`;

    try {
        const res = await HrmsCommon.apiFetch("/api/attendance/leaves/my");
        const list = res.data || [];

        if (list.length === 0) {
            tbody.innerHTML = `<tr><td colspan="8" class="text-center text-muted py-4">目前尚無請假申請紀錄</td></tr>`;
            return;
        }

        tbody.innerHTML = list.map(item => {
            const canCancel = item.status === "PENDING" || item.status === "DRAFT";
            const actionHtml = canCancel
                ? `<button type="button" class="btn btn-sm btn-outline-danger" onclick="cancelLeaveRequest(${item.leaveRequestId})">撤銷</button>`
                : `<span class="text-muted small">-</span>`;

            return `
                <tr>
                    <td class="fw-semibold">${item.leaveTypeName}</td>
                    <td class="font-monospace">${item.startAtDisplay}</td>
                    <td class="font-monospace">${item.endAtDisplay}</td>
                    <td class="fw-semibold">${item.requestedHoursDisplay}</td>
                    <td class="text-muted">${item.reason}</td>
                    <td><span class="${getLeaveStatusBadge(item.status)}">${item.statusLabel}</span></td>
                    <td class="text-muted small">${item.decisionNote || "-"}</td>
                    <td class="text-end">${actionHtml}</td>
                </tr>
            `;
        }).join("");
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="8" class="text-center text-danger py-4">${err.message}</td></tr>`;
    }
}

async function loadLeaveTypes() {
    const select = document.getElementById("leaveTypeSelect");
    if (!select) return;
    try {
        const res = await HrmsCommon.apiFetch("/api/attendance/leaves/types");
        const types = res.data || [];
        select.innerHTML = `<option value="">請選擇假別...</option>` +
            types.map(t => {
                const name = t.leaveTypeName || t.typeName || "未命名假別";
                const code = t.leaveTypeCode || t.typeCode || "";
                return `<option value="${t.leaveTypeId}">${name} (${code})</option>`;
            }).join("");
    } catch (err) {
        select.innerHTML = `<option value="">載入假別失敗</option>`;
    }
}

async function cancelLeaveRequest(id) {
    if (!confirm("確定要撤銷這筆待審核的請假申請嗎？")) return;

    try {
        const res = await HrmsCommon.apiFetch(`/api/attendance/leaves/${id}/cancel`, {
            method: "PATCH"
        });
        HrmsCommon.showToast(res.message || "已撤銷請假申請");
        await loadMyLeaves();
    } catch (err) {
        HrmsCommon.showToast(err.message || "撤銷失敗", "danger");
    }
}
