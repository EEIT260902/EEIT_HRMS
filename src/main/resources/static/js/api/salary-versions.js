const VERSION_API = '/api/payroll/salary-versions';
const COMP_API = '/api/payroll/components';
const ACTIVE_EMP_API = '/api/payroll/active-employees';

let allVersions = [];
let availableComponents = [];
let activeEmployees = [];
let empMap = {};
let currentViewingVersion = null;

function esc(str) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.escapeHtml) {
        return HrmsCommon.escapeHtml(str);
    }
    return String(str ?? '').replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
}

document.addEventListener('DOMContentLoaded', async () => {
    await Promise.all([
        loadActiveEmployees(),
        loadAvailableComponents()
    ]);
    await loadVersions();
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
        activeEmployees = Array.isArray(res) ? res : (res.data || []);
        empMap = {};
        activeEmployees.forEach(e => {
            empMap[e.employeeId] = `${e.fullName} (${e.employeeNo})`;
        });

        const empSelect = document.getElementById('employeeId');
        if (empSelect) {
            empSelect.innerHTML = activeEmployees.map(e =>
                `<option value="${e.employeeId}">${esc(e.fullName)} (${esc(e.employeeNo)}) - ${esc(e.departmentName || '')}</option>`
            ).join('');
        }
    } catch (err) {
        notify(err.message || '無法載入在職員工名單', true);
    }
}

function getEmpDisplay(v) {
    return v.employeeName || empMap[v.employeeId] || `員工 #${v.employeeId}`;
}

async function loadAvailableComponents() {
    try {
        const res = await HrmsCommon.apiFetch(COMP_API);
        availableComponents = Array.isArray(res) ? res : (res.data || []);
    } catch (err) {
        console.error(err);
    }
}

function getComponentOptionsHtml(selectedId = null) {
    return availableComponents
        .filter(c => c.isActive || c.componentId == selectedId)
        .map(c => `<option value="${c.componentId}" ${c.componentId == selectedId ? 'selected' : ''}>${esc(c.componentName)} (${esc(c.componentCode)})</option>`)
        .join('');
}

function getComponentNameById(compId) {
    const found = availableComponents.find(c => c.componentId == compId);
    return found ? found.componentName : `項目 #${compId}`;
}

async function loadVersions() {
    try {
        const res = await HrmsCommon.apiFetch(VERSION_API);
        allVersions = Array.isArray(res) ? res : (res.data || []);
        renderTable(allVersions);
    } catch (err) {
        notify(err.message || '無法載入核薪版本', true);
    }
}

function renderStatusBadge(status) {
    if (status === 'ACTIVE') return '<span class="badge bg-success-subtle text-success border border-success-subtle">生效中</span>';
    if (status === 'DRAFT') return '<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle">草稿</span>';
    return '<span class="badge bg-secondary-subtle text-secondary border border-secondary-subtle">已停用</span>';
}

function renderTable(list) {
    const tbody = document.getElementById('versionTableBody');
    document.getElementById('recordCount').textContent = `共 ${list.length} 筆 · 第 1/1 頁`;

    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-4">尚無員工核薪紀錄</td></tr>`;
        return;
    }

    tbody.innerHTML = list.map(v => `
        <tr>
            <td class="fw-medium">${esc(getEmpDisplay(v))} <span class="badge bg-light text-dark border ms-1">v${v.version}</span></td>
            <td>${esc(v.effectiveFrom)}</td>
            <td>${esc(v.effectiveTo || '—')}</td>
            <td>${renderStatusBadge(v.status)}</td>
            <td class="text-end">
                <button type="button" class="btn btn-sm btn-outline-primary" onclick="showDetailView(${v.salaryStructureId})">查看明細</button>
            </td>
        </tr>
    `).join('');
}

function filterTable() {
    const kw = document.getElementById('searchInput').value.trim().toLowerCase();
    const status = document.getElementById('statusFilter').value;
    const filtered = allVersions.filter(v => {
        const name = getEmpDisplay(v).toLowerCase();
        const matchKw = !kw || name.includes(kw);
        const matchStatus = status === 'ALL' || v.status === status;
        return matchKw && matchStatus;
    });
    renderTable(filtered);
}

function resetFilters() {
    document.getElementById('searchInput').value = '';
    document.getElementById('statusFilter').value = 'ALL';
    renderTable(allVersions);
}

function switchView(viewName) {
    document.getElementById('listView').hidden = (viewName !== 'list');
    document.getElementById('detailView').hidden = (viewName !== 'detail');
    document.getElementById('formView').hidden = (viewName !== 'form');
}

function showListView() { switchView('list'); }

function showDetailView(id) {
    const v = allVersions.find(item => item.salaryStructureId === id);
    if (!v) return;
    currentViewingVersion = v;

    document.getElementById('detailPageTitle').textContent = `員工核薪與版本 #${v.salaryStructureId} (v${v.version})`;
    document.getElementById('detailEmpName').textContent = getEmpDisplay(v);
    document.getElementById('detailEffectiveFrom').textContent = v.effectiveFrom;
    document.getElementById('detailEffectiveTo').textContent = v.effectiveTo || '—';
    document.getElementById('detailRemark').textContent = v.remark || '—';
    document.getElementById('detailMetaText').textContent = `紀錄 #${v.salaryStructureId} · Version ${v.version} · 模組 C-02`;

    const badgeHtml = renderStatusBadge(v.status);
    document.getElementById('detailStatusBadge').outerHTML = badgeHtml.replace('<span', '<span id="detailStatusBadge"');
    document.getElementById('detailStatusInnerBadge').outerHTML = badgeHtml.replace('<span', '<span id="detailStatusInnerBadge"');

    const itemsBody = document.getElementById('detailItemsTableBody');
    if (v.items && v.items.length > 0) {
        itemsBody.innerHTML = v.items.map(it => `
            <tr>
                <td>${esc(getComponentNameById(it.componentId))}</td>
                <td class="fw-semibold">NT$ ${Number(it.amount).toLocaleString('zh-TW', { maximumFractionDigits: 0 })}</td>
                <td class="text-muted">${esc(it.remark || '—')}</td>
            </tr>
        `).join('');
    } else {
        itemsBody.innerHTML = `<tr><td colspan="3" class="text-muted">無明細項目</td></tr>`;
    }

    switchView('detail');
}

function createNewVersionFromDetail() {
    if (!currentViewingVersion) return;
    document.getElementById('formPageTitle').textContent = `建立新版本（基於 ${getEmpDisplay(currentViewingVersion)} v${currentViewingVersion.version}）`;
    document.getElementById('employeeId').value = currentViewingVersion.employeeId;
    document.getElementById('effectiveFrom').value = new Date().toISOString().split('T')[0];
    document.getElementById('effectiveTo').value = '';
    document.getElementById('status').value = 'ACTIVE';
    document.getElementById('remark').value = `調薪新版本（原 v${currentViewingVersion.version}）`;

    const container = document.getElementById('structureItemsContainer');
    container.innerHTML = '';
    if (currentViewingVersion.items && currentViewingVersion.items.length > 0) {
        currentViewingVersion.items.forEach(it => addItemRow(it.componentId, it.amount, it.remark || ''));
    } else {
        addItemRow();
    }

    switchView('form');
}

function addItemRow(compId = null, amount = '', remark = '') {
    const container = document.getElementById('structureItemsContainer');
    const div = document.createElement('div');
    div.className = 'row g-2 align-items-end mb-2 p-2 border rounded bg-light item-row';
    div.innerHTML = `
        <div class="col-md-4">
            <label class="form-label small fw-semibold mb-1">薪資項目 <span class="text-danger">*</span></label>
            <select class="form-select form-select-sm item-component-id" required>${getComponentOptionsHtml(compId)}</select>
        </div>
        <div class="col-md-3">
            <label class="form-label small fw-semibold mb-1">金額 <span class="text-danger">*</span></label>
            <input type="number" step="0.01" min="0" class="form-control form-control-sm item-amount" value="${esc(amount)}" placeholder="0" required>
        </div>
        <div class="col-md-4">
            <label class="form-label small fw-semibold mb-1">備註 <span class="text-danger">*</span></label>
            <input type="text" class="form-control form-control-sm item-remark" value="${esc(remark)}" placeholder="項目說明" required>
        </div>
        <div class="col-md-1 text-end">
            <button type="button" class="btn btn-sm btn-outline-danger w-100" onclick="removeItemRow(this)">移除</button>
        </div>
    `;
    container.appendChild(div);
}

function removeItemRow(btn) {
    const rows = document.querySelectorAll('#structureItemsContainer .item-row');
    if (rows.length <= 1) {
        notify('至少需保留一列核薪項目', true);
        return;
    }
    btn.closest('.item-row').remove();
}

function showFormView() {
    document.getElementById('formPageTitle').textContent = '新增員工核薪與版本';
    const empSelect = document.getElementById('employeeId');
    if (empSelect && activeEmployees.length > 0) {
        const wang = activeEmployees.find(e => e.employeeNo === '20250210090000003');
        empSelect.value = wang ? wang.employeeId : activeEmployees[0].employeeId;
    }
    document.getElementById('effectiveFrom').value = new Date().toISOString().split('T')[0];
    document.getElementById('effectiveTo').value = '';
    document.getElementById('status').value = 'ACTIVE';
    document.getElementById('remark').value = '';

    const container = document.getElementById('structureItemsContainer');
    container.innerHTML = '';
    addItemRow(null, '56000', '核定本薪');

    switchView('form');
}

async function saveSalaryVersion(event) {
    event.preventDefault();
    const itemRows = document.querySelectorAll('#structureItemsContainer .item-row');

    const items = Array.from(itemRows).map(row => ({
        componentId: Number(row.querySelector('.item-component-id').value),
        amount: parseFloat(row.querySelector('.item-amount').value),
        remark: row.querySelector('.item-remark').value.trim()
    }));

    const payload = {
        salaryStructureId: null,
        employeeId: Number(document.getElementById('employeeId').value),
        effectiveFrom: document.getElementById('effectiveFrom').value,
        effectiveTo: document.getElementById('effectiveTo').value || null,
        status: document.getElementById('status').value,
        remark: document.getElementById('remark').value.trim(),
        items: items
    };

    try {
        const result = await HrmsCommon.apiFetch(VERSION_API, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        notify(result.message || '建立核薪版本成功');
        showListView();
        loadVersions();
    } catch (err) {
        notify(err.message || '儲存失敗', true);
    }
}
