const PERIOD_API = '/api/payroll/periods';
let allPeriods = [];
let currentPeriod = null;

document.addEventListener('DOMContentLoaded', loadPeriods);

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

async function loadPeriods() {
    try {
        const res = await HrmsCommon.apiFetch(PERIOD_API);
        allPeriods = Array.isArray(res) ? res : (res.data || []);
        renderTable(allPeriods);
    } catch (err) {
        notify(err.message || '無法載入薪資週期', true);
    }
}

function renderStatusBadge(status) {
    if (status === 'PUBLISHED') return '<span class="badge bg-success-subtle text-success border border-success-subtle">已發布</span>';
    if (status === 'FINALIZED') return '<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle">已結算／鎖定</span>';
    return '<span class="badge bg-secondary-subtle text-secondary border border-secondary-subtle">草稿</span>';
}

function renderTable(list) {
    const tbody = document.getElementById('periodTableBody');
    document.getElementById('recordCount').textContent = `共 ${list.length} 筆 · 第 1/1 頁`;

    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-4">尚無薪資週期紀錄</td></tr>`;
        return;
    }

    tbody.innerHTML = list.map(p => `
        <tr>
            <td>${p.periodStart}</td>
            <td>${p.periodEnd}</td>
            <td>${renderStatusBadge(p.status)}</td>
            <td>${p.finalizedAt ? p.finalizedAt.replace('T', ' ').substring(0, 16) : '—'}</td>
            <td>${p.publishedAt ? p.publishedAt.replace('T', ' ').substring(0, 16) : '—'}</td>
            <td class="text-end">
                <button type="button" class="btn btn-sm btn-outline-primary" onclick="showDetailView(${p.periodId})">查看明細</button>
            </td>
        </tr>
    `).join('');
}

function filterTable() {
    const status = document.getElementById('statusFilter').value;
    renderTable(allPeriods.filter(p => status === 'ALL' || p.status === status));
}

function resetFilters() {
    document.getElementById('statusFilter').value = 'ALL';
    renderTable(allPeriods);
}

function showFormView() {
    currentPeriod = null;
    document.getElementById('formPageTitle').textContent = '新增薪資週期與結算';
    document.getElementById('periodId').value = '';
    document.getElementById('periodStart').value = '2027-01-01';
    document.getElementById('periodEnd').value = '2027-01-31';
    document.getElementById('periodStart').disabled = false;
    document.getElementById('periodEnd').disabled = false;
    document.getElementById('statusDisplay').textContent = '草稿 (DRAFT)';
    document.getElementById('finalizedAtDisplay').textContent = '—';
    document.getElementById('publishedAtDisplay').textContent = '—';
    document.getElementById('btnSavePeriod').hidden = false;
    document.getElementById('btnFinalize').hidden = true;
    document.getElementById('btnPublish').hidden = true;

    document.getElementById('listView').hidden = true;
    document.getElementById('formView').hidden = false;
}

function showDetailView(id) {
    const p = allPeriods.find(x => x.periodId === id);
    if (!p) return;
    currentPeriod = p;

    document.getElementById('formPageTitle').textContent = `薪資週期 #${p.periodId} (${p.periodStart} ~ ${p.periodEnd})`;
    document.getElementById('periodId').value = p.periodId;
    document.getElementById('periodStart').value = p.periodStart;
    document.getElementById('periodEnd').value = p.periodEnd;
    document.getElementById('periodStart').disabled = (p.status !== 'DRAFT');
    document.getElementById('periodEnd').disabled = (p.status !== 'DRAFT');
    document.getElementById('statusDisplay').textContent = p.status;
    document.getElementById('finalizedAtDisplay').textContent = p.finalizedAt ? p.finalizedAt.replace('T', ' ').substring(0, 19) : '—';
    document.getElementById('publishedAtDisplay').textContent = p.publishedAt ? p.publishedAt.replace('T', ' ').substring(0, 19) : '—';

    document.getElementById('btnSavePeriod').hidden = (p.status !== 'DRAFT');
    document.getElementById('btnFinalize').hidden = (p.status !== 'DRAFT');
    document.getElementById('btnPublish').hidden = (p.status !== 'FINALIZED');

    document.getElementById('listView').hidden = true;
    document.getElementById('formView').hidden = false;
}

function showListView() {
    document.getElementById('formView').hidden = true;
    document.getElementById('listView').hidden = false;
}

async function savePeriod(event) {
    event.preventDefault();
    const idVal = document.getElementById('periodId').value;
    const payload = {
        periodId: idVal ? Number(idVal) : null,
        periodStart: document.getElementById('periodStart').value,
        periodEnd: document.getElementById('periodEnd').value,
        status: 'DRAFT'
    };
    try {
        const result = await HrmsCommon.apiFetch(PERIOD_API, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        notify(result.message || '儲存週期成功');
        showListView();
        loadPeriods();
    } catch (err) {
        notify(err.message || '儲存失敗', true);
    }
}

async function finalizePeriod() {
    if (!currentPeriod || !confirm('確定要結算鎖定此薪資週期嗎？鎖定後將禁止重新試算。')) return;
    try {
        const result = await HrmsCommon.apiFetch(`${PERIOD_API}/${currentPeriod.periodId}/finalize`, { method: 'POST' });
        notify(result.message || '週期已結算鎖定');
        showListView();
        loadPeriods();
    } catch (err) {
        notify(err.message || '覆核鎖定失敗（請確認是否具備人事主管權限）', true);
    }
}

async function publishPeriod() {
    if (!currentPeriod || !confirm('確定要正式發布薪資單嗎？發布後員工端即可查詢明細並收到首頁通知。')) return;
    try {
        const result = await HrmsCommon.apiFetch(`${PERIOD_API}/${currentPeriod.periodId}/publish`, { method: 'POST' });
        notify(result.message || '薪資單已正式發布');
        showListView();
        loadPeriods();
    } catch (err) {
        notify(err.message || '正式發布失敗', true);
    }
}
