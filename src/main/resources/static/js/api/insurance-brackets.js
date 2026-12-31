const BRACKET_API = '/api/payroll/brackets';
let allBrackets = [];
let currentBracket = null;

document.addEventListener('DOMContentLoaded', loadBrackets);

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

async function loadBrackets() {
    try {
        const res = await HrmsCommon.apiFetch(BRACKET_API);
        allBrackets = Array.isArray(res) ? res : (res.data || []);
        renderTable(allBrackets);
    } catch (err) {
        notify(err.message || '無法載入保險級距', true);
    }
}

function fmtMoney(val) {
    return 'NT$ ' + Number(val || 0).toLocaleString('zh-TW', { maximumFractionDigits: 0 });
}

function renderTable(list) {
    const tbody = document.getElementById('bracketTableBody');
    document.getElementById('recordCount').textContent = `共 ${list.length} 筆 · 第 1/1 頁`;

    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-4">查無符合條件的保險級距</td></tr>`;
        return;
    }

    tbody.innerHTML = list.map(b => `
        <tr>
            <td><span class="badge bg-primary-subtle text-primary">${b.insuranceType}</span></td>
            <td>${fmtMoney(b.wageFrom)}</td>
            <td>${fmtMoney(b.wageTo)}</td>
            <td class="fw-bold">${fmtMoney(b.insuredAmount)}</td>
            <td>${b.effectiveFrom}</td>
            <td class="text-end">
                <button type="button" class="btn btn-sm btn-outline-primary" onclick="showDetailView(${b.bracketId})">查看明細</button>
            </td>
        </tr>
    `).join('');
}

function filterTable() {
    const kw = document.getElementById('searchInput').value.trim().toLowerCase();
    const type = document.getElementById('typeFilter').value;
    const filtered = allBrackets.filter(b => {
        const matchKw = !kw || b.insuranceType.toLowerCase().includes(kw);
        const matchType = type === 'ALL' || b.insuranceType === type;
        return matchKw && matchType;
    });
    renderTable(filtered);
}

function resetFilters() {
    document.getElementById('searchInput').value = '';
    document.getElementById('typeFilter').value = 'ALL';
    renderTable(allBrackets);
}

function switchView(v) {
    document.getElementById('listView').hidden = (v !== 'list');
    document.getElementById('detailView').hidden = (v !== 'detail');
    document.getElementById('formView').hidden = (v !== 'form');
}

function showListView() { switchView('list'); }

function showDetailView(id) {
    const b = allBrackets.find(x => x.bracketId === id);
    if (!b) return;
    currentBracket = b;

    document.getElementById('detailPageTitle').textContent = `保險級距 #${b.bracketId}`;
    document.getElementById('detailType').textContent = b.insuranceType;
    document.getElementById('detailWageFrom').textContent = fmtMoney(b.wageFrom);
    document.getElementById('detailWageTo').textContent = fmtMoney(b.wageTo);
    document.getElementById('detailInsured').textContent = fmtMoney(b.insuredAmount);
    document.getElementById('detailFrom').textContent = b.effectiveFrom;
    document.getElementById('detailTo').textContent = b.effectiveTo || '—';
    document.getElementById('detailMeta').textContent = `紀錄 #${b.bracketId} · 模組 C-04`;
    switchView('detail');
}

function editFromDetail() {
    if (!currentBracket) return;
    document.getElementById('formPageTitle').textContent = `編輯保險級距 #${currentBracket.bracketId}`;
    document.getElementById('bracketId').value = currentBracket.bracketId;
    document.getElementById('insuranceType').value = currentBracket.insuranceType;
    document.getElementById('wageFrom').value = currentBracket.wageFrom;
    document.getElementById('wageTo').value = currentBracket.wageTo;
    document.getElementById('insuredAmount').value = currentBracket.insuredAmount;
    document.getElementById('effectiveFrom').value = currentBracket.effectiveFrom;
    document.getElementById('effectiveTo').value = currentBracket.effectiveTo || '';
    document.getElementById('btnDeleteInForm').style.display = 'inline-block';
    switchView('form');
}

function showFormView() {
    document.getElementById('formPageTitle').textContent = '新增保險級距';
    document.getElementById('bracketId').value = '';
    document.getElementById('insuranceType').value = 'LABOR';
    document.getElementById('wageFrom').value = '';
    document.getElementById('wageTo').value = '';
    document.getElementById('insuredAmount').value = '';
    document.getElementById('effectiveFrom').value = '2026-01-01';
    document.getElementById('effectiveTo').value = '';
    document.getElementById('btnDeleteInForm').style.display = 'none';
    switchView('form');
}

async function saveBracket(event) {
    event.preventDefault();
    const idVal = document.getElementById('bracketId').value;
    const payload = {
        bracketId: idVal ? Number(idVal) : null,
        insuranceType: document.getElementById('insuranceType').value,
        wageFrom: parseFloat(document.getElementById('wageFrom').value),
        wageTo: parseFloat(document.getElementById('wageTo').value),
        insuredAmount: parseFloat(document.getElementById('insuredAmount').value),
        effectiveFrom: document.getElementById('effectiveFrom').value,
        effectiveTo: document.getElementById('effectiveTo').value || null
    };

    try {
        const result = await HrmsCommon.apiFetch(BRACKET_API, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        notify(result.message || '儲存保險級距成功');
        showListView();
        loadBrackets();
    } catch (err) {
        notify(err.message || '儲存失敗', true);
    }
}

async function deleteCurrentBracket() {
    const id = document.getElementById('bracketId').value;
    if (!id || !confirm('確定要刪除此保險級距嗎？')) return;
    try {
        const result = await HrmsCommon.apiFetch(`${BRACKET_API}/${id}`, { method: 'DELETE' });
        notify(result.message || '刪除成功');
        showListView();
        loadBrackets();
    } catch (err) {
        notify(err.message || '刪除失敗', true);
    }
}

async function testBracketCalc() {
    const salary = document.getElementById('testSalaryInput').value;
    if (!salary) return;
    try {
        const res = await HrmsCommon.apiFetch(`${BRACKET_API}/calc?salary=${encodeURIComponent(salary)}`);
        const data = res.data || res;
        document.getElementById('calcLaborText').textContent =
            `級距 NT$ ${Number(data.laborInsuredAmount).toLocaleString()} ｜ 自付 NT$ ${data.laborEmployeeFee} ｜ 雇主 NT$ ${data.laborEmployerFee}`;
        document.getElementById('calcHealthText').textContent =
            `級距 NT$ ${Number(data.healthInsuredAmount).toLocaleString()} ｜ 自付 NT$ ${data.healthEmployeeFee} ｜ 雇主 NT$ ${data.healthEmployerFee}`;
        document.getElementById('calcTotalText').textContent =
            `自付 NT$ ${data.totalEmployeeDeduction} ／ 雇主 NT$ ${data.totalEmployerContribution}`;
        document.getElementById('calcResultBanner').hidden = false;
        notify('已依月薪自動對應勞健保級距並完成試算');
    } catch (err) {
        notify(err.message || '試算失敗', true);
    }
}
