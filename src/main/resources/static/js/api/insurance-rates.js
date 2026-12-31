const RATE_API = '/api/payroll/rates';
let allRates = [];
let currentRate = null;

document.addEventListener('DOMContentLoaded', loadRates);

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

async function loadRates() {
    try {
        const res = await HrmsCommon.apiFetch(RATE_API);
        allRates = Array.isArray(res) ? res : (res.data || []);
        renderTable(allRates);
    } catch (err) {
        notify(err.message || '無法載入保險費率', true);
    }
}

function renderTable(list) {
    const tbody = document.getElementById('rateTableBody');
    document.getElementById('recordCount').textContent = `共 ${list.length} 筆 · 第 1/1 頁`;

    tbody.innerHTML = list.map(r => `
        <tr>
            <td><span class="badge bg-primary-subtle text-primary">${r.insuranceType}</span></td>
            <td>${r.rate}</td>
            <td>${r.employeeRatio}</td>
            <td>${r.employerRatio}</td>
            <td>${r.governmentRatio}</td>
            <td class="text-end"><button type="button" class="btn btn-sm btn-outline-primary" onclick="editRate(${r.insuranceRateId})">查看明細</button></td>
        </tr>
    `).join('');
}

function filterTable() {
    const kw = document.getElementById('searchInput').value.trim().toLowerCase();
    renderTable(allRates.filter(r => !kw || r.insuranceType.toLowerCase().includes(kw)));
}

function resetFilters() {
    document.getElementById('searchInput').value = '';
    renderTable(allRates);
}

function showFormView() {
    document.getElementById('formPageTitle').textContent = '新增保險費率';
    document.getElementById('insuranceRateId').value = '';
    document.getElementById('insuranceType').value = 'LABOR';
    document.getElementById('rate').value = '';
    document.getElementById('employeeRatio').value = '';
    document.getElementById('employerRatio').value = '';
    document.getElementById('governmentRatio').value = '';
    document.getElementById('effectiveFrom').value = '2026-01-01';
    document.getElementById('effectiveTo').value = '';
    document.getElementById('btnDeleteInForm').style.display = 'none';
    document.getElementById('listView').hidden = true;
    document.getElementById('formView').hidden = false;
}

function editRate(id) {
    const r = allRates.find(x => x.insuranceRateId === id);
    if (!r) return;
    currentRate = r;
    document.getElementById('formPageTitle').textContent = `編輯保險費率 #${r.insuranceRateId}`;
    document.getElementById('insuranceRateId').value = r.insuranceRateId;
    document.getElementById('insuranceType').value = r.insuranceType;
    document.getElementById('rate').value = r.rate;
    document.getElementById('employeeRatio').value = r.employeeRatio;
    document.getElementById('employerRatio').value = r.employerRatio;
    document.getElementById('governmentRatio').value = r.governmentRatio;
    document.getElementById('effectiveFrom').value = r.effectiveFrom;
    document.getElementById('effectiveTo').value = r.effectiveTo || '';
    document.getElementById('btnDeleteInForm').style.display = 'inline-block';
    document.getElementById('listView').hidden = true;
    document.getElementById('formView').hidden = false;
}

function showListView() {
    document.getElementById('formView').hidden = true;
    document.getElementById('listView').hidden = false;
}

async function saveRate(event) {
    event.preventDefault();
    const idVal = document.getElementById('insuranceRateId').value;
    const payload = {
        insuranceRateId: idVal ? Number(idVal) : null,
        insuranceType: document.getElementById('insuranceType').value,
        rate: parseFloat(document.getElementById('rate').value),
        employeeRatio: parseFloat(document.getElementById('employeeRatio').value),
        employerRatio: parseFloat(document.getElementById('employerRatio').value),
        governmentRatio: parseFloat(document.getElementById('governmentRatio').value),
        effectiveFrom: document.getElementById('effectiveFrom').value,
        effectiveTo: document.getElementById('effectiveTo').value || null
    };

    try {
        const result = await HrmsCommon.apiFetch(RATE_API, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        notify(result.message || '儲存保險費率成功');
        showListView();
        loadRates();
    } catch (err) {
        notify(err.message || '儲存失敗', true);
    }
}

async function deleteCurrentRate() {
    const id = document.getElementById('insuranceRateId').value;
    if (!id || !confirm('確定要刪除此費率嗎？')) return;
    try {
        const result = await HrmsCommon.apiFetch(`${RATE_API}/${id}`, { method: 'DELETE' });
        notify(result.message || '刪除成功');
        showListView();
        loadRates();
    } catch (err) {
        notify(err.message || '刪除失敗', true);
    }
}
