const PAYSLIP_API = '/api/payroll/payslips';
let allPayslips = [];
let currentViewingPayslip = null;

// 對齊組長 SQL 裡的 10 位正式員工名單
const empNames = {
    1: '林雅婷', 2: '陳建宏', 3: '王小明', 4: '張哲維', 5: '許雅筑',
    6: '吳佳穎', 7: '鄭宇軒', 8: '蔡宗翰', 9: '黃詩涵', 10: '周志遠'
};

document.addEventListener('DOMContentLoaded', loadPayslips);

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

function getEmpName(s) {
    return s.employeeName || empNames[s.employeeId] || `員工 #${s.employeeId}`;
}

async function loadPayslips() {
    try {
        const res = await HrmsCommon.apiFetch(PAYSLIP_API);
        allPayslips = Array.isArray(res) ? res : (res.data || []);
        renderTable(allPayslips);
    } catch (err) {
        notify(err.message || '無法載入薪資單清冊', true);
    }
}

function fmtMoney(val) {
    return 'NT$ ' + Number(val || 0).toLocaleString('zh-TW', { maximumFractionDigits: 0 });
}

function renderTable(list) {
    const tbody = document.getElementById('payslipTableBody');
    document.getElementById('recordCount').textContent = `共 ${list.length} 筆 · 第 1/1 頁`;
    document.getElementById('kpiTotalCount').textContent = `${list.length} 筆`;
    if (list.length > 0) {
        document.getElementById('kpiLatestNet').textContent = fmtMoney(list[list.length - 1].netAmount);
    } else {
        document.getElementById('kpiLatestNet').textContent = 'NT$ 0';
    }

    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-4">查無符合條件的薪資單紀錄</td></tr>`;
        return;
    }

    const statusMap = {
        'PUBLISHED': '<span class="badge bg-success-subtle text-success border border-success-subtle">已發布</span>',
        'FINALIZED': '<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle">已結算／確認</span>',
        'DRAFT': '<span class="badge bg-secondary-subtle text-secondary border border-secondary-subtle">草稿</span>'
    };

    tbody.innerHTML = list.map(s => `
        <tr>
            <td class="fw-medium">${getEmpName(s)}</td>
            <td>週期 #${s.periodId}</td>
            <td>
                <span class="badge bg-light text-dark border">v${s.revisionNo}</span>
                ${s.isCurrent ? '<small class="text-success fw-semibold ms-1">(現行)</small>' : '<small class="text-muted ms-1">(歷史)</small>'}
            </td>
            <td class="fw-bold text-dark">${fmtMoney(s.netAmount)}</td>
            <td>${statusMap[s.status] || s.status}</td>
            <td class="text-end">
                <button type="button" class="btn btn-sm btn-outline-primary" onclick="openPayslipDetail(${s.payslipId})">查看明細</button>
            </td>
        </tr>
    `).join('');
}

function filterTable() {
    const status = document.getElementById('statusFilter').value;
    renderTable(allPayslips.filter(s => status === 'ALL' || s.status === status));
}

function resetFilters() {
    document.getElementById('statusFilter').value = 'ALL';
    renderTable(allPayslips);
}

function openPayslipDetail(id) {
    const s = allPayslips.find(x => x.payslipId === id);
    if (!s) return;
    currentViewingPayslip = s;

    document.getElementById('detailTitle').textContent = `${getEmpName(s)} · 薪資單明細 (v${s.revisionNo})`;
    document.getElementById('detailGross').textContent = fmtMoney(s.grossAmount);
    document.getElementById('detailDeduction').textContent = fmtMoney(s.deductionAmount);
    document.getElementById('detailNet').textContent = fmtMoney(s.netAmount);

    const itemsBody = document.getElementById('detailItemsBody');
    itemsBody.innerHTML = (s.items || []).map(it => `
        <tr>
            <td><code>${it.componentCodeSnapshot}</code></td>
            <td>${it.componentNameSnapshot}</td>
            <td>${it.itemType === 'EARNING'
                ? '<span class="badge bg-success-subtle text-success">應發加項</span>'
                : '<span class="badge bg-danger-subtle text-danger">法定代扣</span>'}</td>
            <td class="fw-semibold">${fmtMoney(it.amount)}</td>
            <td class="text-muted small">${it.calculationBasis || '—'}</td>
        </tr>
    `).join('');

    const dialog = document.getElementById('payslipDetailDialog');
    if (dialog) dialog.showModal();
}

// [C-08 #64] 呼叫後端 API 開立修訂版 (v1 -> v2)，保留原版歷史快照
async function createRevision() {
    if (!currentViewingPayslip) return;
    const empName = getEmpName(currentViewingPayslip);
    if (!confirm(`確定要為「${empName}」開立 v${currentViewingPayslip.revisionNo + 1} 修訂草稿嗎？（原 v${currentViewingPayslip.revisionNo} 紀錄將完整保留不覆寫）`)) {
        return;
    }

    try {
        const result = await HrmsCommon.apiFetch(`${PAYSLIP_API}/${currentViewingPayslip.payslipId}/revise`, {
            method: 'POST'
        });
        document.getElementById('payslipDetailDialog')?.close();
        notify(result.message || `已成功開立 v${currentViewingPayslip.revisionNo + 1} 修訂版`);
        loadPayslips();
    } catch (err) {
        notify(err.message || '開立修訂版失敗', true);
    }
}
