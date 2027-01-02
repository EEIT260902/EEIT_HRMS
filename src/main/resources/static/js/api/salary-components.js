const API_URL = '/api/payroll/components';
let allComponents = [];

document.addEventListener('DOMContentLoaded', loadComponents);

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

async function loadComponents() {
    try {
        const res = await HrmsCommon.apiFetch(API_URL);
        allComponents = Array.isArray(res) ? res : (res.data || []);
        renderTable(allComponents);
    } catch (err) {
        notify(err.message || '無法載入薪資項目', true);
    }
}

function renderTable(list) {
    const tbody = document.getElementById('componentTableBody');
    document.getElementById('recordCount').textContent = `共 ${list.length} 筆 · 第 1/1 頁`;

    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-4">查無符合條件的薪資項目</td></tr>`;
        return;
    }

    const typeMap = { 'EARNING': '收入', 'DEDUCTION': '扣款', 'EMPLOYER_CONTRIBUTION': '雇主負擔' };

    tbody.innerHTML = list.map(item => `
        <tr>
            <td><code class="fw-semibold">${item.componentCode}</code></td>
            <td class="fw-medium">${item.componentName}</td>
            <td>${typeMap[item.componentType] || item.componentType}</td>
            <td>NT$ ${Number(item.defaultAmount).toLocaleString('zh-TW', { maximumFractionDigits: 0 })}</td>
            <td>
                ${item.isActive
                    ? '<span class="badge bg-success-subtle text-success border border-success-subtle">啟用</span>'
                    : '<span class="badge bg-secondary-subtle text-secondary border border-secondary-subtle">停用</span>'}
            </td>
            <td class="text-end">
                <button type="button" class="btn btn-sm btn-outline-primary" onclick="showDetailView(${item.componentId})">查看明細</button>
            </td>
        </tr>
    `).join('');
}

function filterTable() {
    const kw = document.getElementById('searchInput').value.trim().toLowerCase();
    const status = document.getElementById('statusFilter').value;

    const filtered = allComponents.filter(item => {
        const matchKw = !kw || item.componentCode.toLowerCase().includes(kw) || item.componentName.toLowerCase().includes(kw);
        const matchStatus = status === 'ALL' || (status === 'ACTIVE' && item.isActive) || (status === 'INACTIVE' && !item.isActive);
        return matchKw && matchStatus;
    });
    renderTable(filtered);
}

function resetFilters() {
    document.getElementById('searchInput').value = '';
    document.getElementById('statusFilter').value = 'ALL';
    document.getElementById('dateFrom').value = '';
    document.getElementById('dateTo').value = '';
    renderTable(allComponents);
}

function showFormView() {
    document.getElementById('formPageTitle').textContent = '新增薪資項目';
    document.getElementById('componentId').value = '';
    document.getElementById('componentCode').value = '';
    document.getElementById('componentCode').readOnly = false;
    document.getElementById('componentName').value = '';
    document.getElementById('componentType').value = 'EARNING';
    document.getElementById('defaultAmount').value = '';
    document.getElementById('isTaxable').value = 'true';
    document.getElementById('isActive').value = 'true';
    document.getElementById('btnDeleteInForm').style.display = 'none';

    document.getElementById('listView').hidden = true;
    document.getElementById('formView').hidden = false;
}

function showDetailView(id) {
    const item = allComponents.find(c => c.componentId === id);
    if (!item) return;

    document.getElementById('formPageTitle').textContent = `薪資項目明細 · ${item.componentName}`;
    document.getElementById('componentId').value = item.componentId;
    document.getElementById('componentCode').value = item.componentCode;
    document.getElementById('componentName').value = item.componentName;
    document.getElementById('componentType').value = item.componentType;
    document.getElementById('defaultAmount').value = item.defaultAmount;
    document.getElementById('isTaxable').value = String(item.isTaxable);
    document.getElementById('isActive').value = String(item.isActive);
    document.getElementById('btnDeleteInForm').style.display = 'inline-block';

    document.getElementById('listView').hidden = true;
    document.getElementById('formView').hidden = false;
}

function showListView() {
    document.getElementById('formView').hidden = true;
    document.getElementById('listView').hidden = false;
}

async function saveComponent(event) {
    event.preventDefault();
    const idVal = document.getElementById('componentId').value;

    const payload = {
        componentId: idVal ? Number(idVal) : null,
        componentCode: document.getElementById('componentCode').value.trim(),
        componentName: document.getElementById('componentName').value.trim(),
        componentType: document.getElementById('componentType').value,
        defaultAmount: parseFloat(document.getElementById('defaultAmount').value),
        isTaxable: document.getElementById('isTaxable').value === 'true',
        isActive: document.getElementById('isActive').value === 'true'
    };

    try {
        const result = await HrmsCommon.apiFetch(API_URL, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        notify(result.message || '儲存成功');
        showListView();
        loadComponents();
    } catch (err) {
        notify(err.message || '儲存失敗', true);
    }
}

async function deleteCurrentItem() {
    const id = document.getElementById('componentId').value;
    if (!id || !confirm('確定要刪除此薪資項目嗎？')) return;

    try {
        const result = await HrmsCommon.apiFetch(`${API_URL}/${id}`, { method: 'DELETE' });
        notify(result.message || '已刪除');
        showListView();
        loadComponents();
    } catch (err) {
        notify(err.message || '無法刪除此項目', true);
    }
}
