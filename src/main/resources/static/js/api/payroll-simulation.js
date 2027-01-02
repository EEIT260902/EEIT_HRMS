const ACTIVE_EMP_API = '/api/payroll/active-employees';
let empMap = {};

function esc(str) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.escapeHtml) {
        return HrmsCommon.escapeHtml(str);
    }
    return String(str ?? '').replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
}

document.addEventListener('DOMContentLoaded', async () => {
    await Promise.all([loadActiveEmployees(), loadPeriods()]);
});

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

async function loadActiveEmployees() {
    try {
        const res = await HrmsCommon.apiFetch(ACTIVE_EMP_API);
        const list = Array.isArray(res) ? res : (res.data || []);
        empMap = {};
        list.forEach(e => {
            empMap[e.employeeId] = e.fullName;
        });

        const empSelect = document.getElementById('employeeId');
        if (empSelect) {
            empSelect.innerHTML = list.map(e =>
                `<option value="${e.employeeId}">${esc(e.fullName)} (${esc(e.employeeNo)})</option>`
            ).join('');
            const wang = list.find(e => e.employeeNo === '20250210090000003');
            if (wang) empSelect.value = wang.employeeId;
        }
    } catch (err) {
        notify(err.message || '無法載入在職員工名單', true);
    }
}

let loadedPeriodsList = [];

async function loadPeriods() {
    try {
        const res = await HrmsCommon.apiFetch('/api/payroll/periods');
        loadedPeriodsList = Array.isArray(res) ? res : (res.data || []);
        const optionsHtml = loadedPeriodsList.map(p =>
            `<option value="${p.periodId}">${esc(p.periodStart)} ~ ${esc(p.periodEnd)} (${esc(p.status)})</option>`
        ).join('');

        const sel = document.getElementById('periodId');
        const batchSel = document.getElementById('batchPeriodId');
        if (sel) sel.innerHTML = optionsHtml;
        if (batchSel) {
            batchSel.innerHTML = optionsHtml;
            batchSel.addEventListener('change', checkPeriodLockState);
        }
        checkPeriodLockState();
    } catch (err) {
        notify(err.message || '無法載入薪資週期', true);
    }
}

function checkPeriodLockState() {
    const batchSel = document.getElementById('batchPeriodId');
    const batchBtn = document.querySelector('button[onclick="runBatchSimulation()"]');
    if (!batchSel || !batchBtn) return;

    const selected = loadedPeriodsList.find(p => p.periodId == batchSel.value);
    const isLocked = selected && selected.status !== 'DRAFT';
    batchBtn.disabled = isLocked;
    batchBtn.textContent = isLocked ? '🔒 週期已定案鎖定（試算禁用）' : '⚡ 執行全員批次試算';
}

async function runBatchSimulation() {
    const periodId = document.getElementById('batchPeriodId').value;
    if (!periodId) {
        notify('請先選擇薪資週期', true);
        return;
    }

    try {
        const result = await HrmsCommon.apiFetch(`/api/payroll/batch-simulate/${periodId}`, { method: 'POST' });
        const drafts = result.data || [];
        const tbody = document.getElementById('batchDraftTableBody');
        tbody.innerHTML = drafts.map(d => `
            <tr>
                <td>#${d.payslipId}</td>
                <td class="fw-bold">${esc(d.employeeName || empMap[d.employeeId] || ('員工 #' + d.employeeId))}</td>
                <td>NT$ ${Number(d.grossAmount).toLocaleString()}</td>
                <td class="text-danger">NT$ ${Number(d.deductionAmount).toLocaleString()}</td>
                <td class="text-success fw-bold">NT$ ${Number(d.netAmount).toLocaleString()}</td>
                <td><span class="badge bg-warning-subtle text-warning-emphasis">${esc(d.status)} (草稿)</span></td>
            </tr>
        `).join('');

        document.getElementById('batchResultArea').hidden = false;
        notify(result.message || '全員批次試算完成');
    } catch (err) {
        notify(err.message || '批次試算失敗', true);
    }
}

async function runSimulation(event) {
    event.preventDefault();
    const payload = {
        employeeId: document.getElementById('employeeId').value,
        periodId: document.getElementById('periodId').value,
        baseAmount: document.getElementById('baseAmount').value,
        allowanceAmount: document.getElementById('allowanceAmount').value,
        deductionAmount: document.getElementById('deductionAmount').value
    };

    try {
        const result = await HrmsCommon.apiFetch('/api/payroll/simulate', {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        const slip = result.data || result;
        document.getElementById('resGross').textContent = `NT$ ${Number(slip.grossAmount).toLocaleString()}`;
        document.getElementById('resDeduction').textContent = `NT$ ${Number(slip.deductionAmount).toLocaleString()}`;
        document.getElementById('resNet').textContent = `NT$ ${Number(slip.netAmount).toLocaleString()}`;
        document.getElementById('simPlaceholder').hidden = true;
        document.getElementById('simResultBox').hidden = false;
        notify(result.message || '單人試算完成');
    } catch (err) {
        notify(err.message || '試算失敗', true);
    }
}
