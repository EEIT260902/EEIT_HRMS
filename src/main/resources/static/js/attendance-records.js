document.addEventListener("DOMContentLoaded", () => {
    const btnClockIn = document.getElementById("btnClockIn");
    const btnClockOut = document.getElementById("btnClockOut");
    const locationInput = document.getElementById("punchLocationInput");
    const monthInput = document.getElementById("monthFilterInput");
    const btnSearch = document.getElementById("btnSearchRecords");
    const tableBody = document.getElementById("attendanceTableBody");
    const liveClockBadge = document.getElementById("liveClockBadge");
    const exportLink = document.getElementById("btnExportRecords");
    const escapeHtml = value => String(value ?? "").replace(/[&<>"']/g, ch => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[ch]));

    function updateLiveClock() {
        if (!liveClockBadge) return;
        const now = new Date();
        liveClockBadge.textContent = "台北時間：" + now.toLocaleString("zh-TW", {
            timeZone: "Asia/Taipei",
            hour12: false
        });
    }
    updateLiveClock();
    setInterval(updateLiveClock, 1000);

    function getStatusBadgeClass(status) {
        switch (status) {
            case "COMPLETE":
                return "badge badge-soft-success";
            case "OPEN":
                return "badge badge-soft-warning";
            case "CORRECTED":
                return "badge badge-soft-info";
            case "ABSENT":
                return "badge badge-soft-danger";
            default:
                return "badge badge-soft-neutral";
        }
    }

    async function submitPunch(punchType) {
        const targetBtn = punchType === "IN" ? btnClockIn : btnClockOut;
        targetBtn.disabled = true;

        try {
            const res = await HrmsCommon.apiFetch("/api/attendance/punch", {
                method: "POST",
                body: JSON.stringify({
                    punchType: punchType,
                    punchMethod: "WEB",
                    punchLocation: locationInput ? locationInput.value.trim() : ""
                })
            });

            HrmsCommon.showToast(res.message || "打卡成功");
            await refreshTodayStatus();
            await loadMyRecords();
        } catch (err) {
            HrmsCommon.showToast(err.message || "打卡失敗", "danger");
            await refreshTodayStatus();
        }
    }

    async function refreshTodayStatus() {
        try {
            const res = await HrmsCommon.apiFetch("/api/attendance/today");
            const data = res.data;
            if (!data) return;

            document.getElementById("todayDateDisplay").textContent = data.workDate || "";
            document.getElementById("todayShiftDisplay").textContent =
                data.shiftName ? `${data.shiftName} (${data.shiftTimeRange})` : "未指派班別";

            const statusBadge = document.getElementById("todayStatusBadge");
            statusBadge.textContent = data.statusLabel || "尚未打卡";
            statusBadge.className = getStatusBadgeClass(data.status);

            document.getElementById("clockInTimeDisplay").textContent = data.clockInTime || "--:--:--";
            document.getElementById("clockOutTimeDisplay").textContent = data.clockOutTime || "--:--:--";

            const hasAssignedShift = Boolean(data.hasAssignedShift);
            btnClockIn.disabled = !hasAssignedShift || data.hasClockedIn;
            btnClockOut.disabled = !hasAssignedShift || !data.hasClockedIn || data.hasClockedOut;
            const punchHint = document.getElementById("punchHint");
            if (punchHint) {
                punchHint.textContent = hasAssignedShift
                    ? "打卡時間由系統伺服器記錄。"
                    : "今日尚未設定有效班別，暫時無法打卡。請聯繫人資。";
            }
        } catch (e) {
            console.error("無法更新今日打卡狀態", e);
        }
    }

    async function loadMyRecords() {
        const monthVal = monthInput ? monthInput.value : "";
        const url = monthVal
            ? `/api/attendance/my-records?month=${encodeURIComponent(monthVal)}`
            : "/api/attendance/my-records";
        if (exportLink) exportLink.href = monthVal
            ? `/api/attendance/my-records/export?month=${encodeURIComponent(monthVal)}`
            : "/api/attendance/my-records/export";

        tableBody.innerHTML = `<tr><td colspan="8" class="text-center text-muted py-4">資料載入中...</td></tr>`;

        try {
            const res = await HrmsCommon.apiFetch(url);
            const list = res.data || [];

            if (list.length === 0) {
                tableBody.innerHTML = `<tr><td colspan="8" class="text-center text-muted py-4">該月份尚無出勤紀錄</td></tr>`;
                return;
            }

            tableBody.innerHTML = list.map(item => {
                const methodText = [item.clockInMethod, item.clockOutMethod].filter(Boolean).join(" / ") || "-";
                const locationText = item.clockInLocation || item.clockOutLocation || "-";

                return `
                    <tr>
                        <td class="fw-semibold font-monospace">${escapeHtml(item.workDate)}</td>
                        <td class="text-muted">${escapeHtml(item.shiftName || "-")}</td>
                        <td class="font-monospace text-success fw-semibold">${escapeHtml(item.clockInTime || "-")}</td>
                        <td class="font-monospace text-primary fw-semibold">${escapeHtml(item.clockOutTime || "-")}</td>
                        <td><span class="badge badge-soft-neutral">${escapeHtml(methodText)}</span></td>
                        <td class="text-muted">${escapeHtml(locationText)}</td>
                        <td class="fw-semibold">${escapeHtml(item.workedHoursDisplay || "-")}</td>
                        <td><span class="${getStatusBadgeClass(item.status)}">${escapeHtml(item.statusLabel)}</span></td>
                    </tr>
                `;
            }).join("");
        } catch (err) {
            tableBody.innerHTML = `<tr><td colspan="8" class="text-center text-danger py-4">${escapeHtml(err.message)}</td></tr>`;
        }
    }

    if (btnClockIn) {
        btnClockIn.addEventListener("click", () => submitPunch("IN"));
    }
    if (btnClockOut) {
        btnClockOut.addEventListener("click", () => submitPunch("OUT"));
    }
    if (btnSearch) {
        btnSearch.addEventListener("click", loadMyRecords);
    }

    loadMyRecords();
});
