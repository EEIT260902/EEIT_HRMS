const PAYSLIP_API = '/api/payroll/payslips';
const ACTIVE_EMP_API = '/api/payroll/active-employees';
let publishedReports = [];
let filteredReports = [];
let empMap = {};

function esc(str) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.escapeHtml) {
        return HrmsCommon.escapeHtml(str);
    }
    return String(str ?? '').replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
}

document.addEventListener('DOMContentLoaded', async () => {
    await loadActiveEmployees();
    await loadPublishedReports();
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
    } catch (err) {
        console.error(err);
    }
}

function getEmpName(r) {
    return r.employeeName || empMap[r.employeeId] || `員工 #${r.employeeId}`;
}

function fmtMoney(val) {
    return 'NT$ ' + Number(val || 0).toLocaleString('zh-TW', { maximumFractionDigits: 0 });
}

async function loadPublishedReports() {
    try {
        const res = await HrmsCommon.apiFetch(PAYSLIP_API);
        const all = Array.isArray(res) ? res : (res.data || []);
        publishedReports = all.filter(s => s.status === 'PUBLISHED');
        filteredReports = [...publishedReports];
        renderReportTable(filteredReports);
    } catch (err) {
        notify(err.message || '無法載入薪資報表資料', true);
    }
}

function renderReportTable(list) {
    const tbody = document.getElementById('reportTableBody');
    document.getElementById('recordCount').textContent = `共 ${list.length} 筆 · 第 1/1 頁`;

    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-4">尚無已正式發布之薪資單紀錄</td></tr>`;
        return;
    }

    tbody.innerHTML = list.map(r => {
        const name = getEmpName(r);
        return `
            <tr>
                <td class="fw-bold">${esc(name)}</td>
                <td>週期 #${r.periodId} <span class="badge bg-light text-dark border ms-1">v${r.revisionNo}</span></td>
                <td class="text-success fw-semibold">${fmtMoney(r.grossAmount)}</td>
                <td class="text-danger">${fmtMoney(r.deductionAmount)}</td>
                <td><span class="badge bg-success-subtle text-success border border-success-subtle">已發布</span></td>
                <td class="text-end">
                    <a class="btn btn-sm btn-outline-primary" href="/payroll/payslips">檢視快照</a>
                </td>
            </tr>
        `;
    }).join('');
}

function filterTable() {
    const kw = document.getElementById('searchInput').value.trim().toLowerCase();
    filteredReports = publishedReports.filter(r => {
        const name = getEmpName(r).toLowerCase();
        const periodStr = `週期 #${r.periodId}`;
        return !kw || name.includes(kw) || periodStr.includes(kw);
    });
    renderReportTable(filteredReports);
}

function resetFilters() {
    document.getElementById('searchInput').value = '';
    document.getElementById('dateFrom').value = '';
    document.getElementById('dateTo').value = '';
    filteredReports = [...publishedReports];
    renderReportTable(filteredReports);
}

function exportCsv() {
    if (filteredReports.length === 0) {
        notify('目前無可匯出的已發布薪資資料', true);
        return;
    }

    const headers = ['薪資單編號', '員工編號', '員工姓名', '薪資週期', '版本號', '應發合計', '代扣合計', '實發淨額', '狀態', '發布時間'];
    const rows = filteredReports.map(r => [
        r.payslipId,
        r.employeeId,
        getEmpName(r),
        `週期#${r.periodId}`,
        `v${r.revisionNo}`,
        r.grossAmount,
        r.deductionAmount,
        r.netAmount,
        '已發布',
        r.publishedAt ? r.publishedAt.replace('T', ' ').substring(0, 19) : ''
    ]);

    const csvContent = '\uFEFF' + [
        headers.join(','),
        ...rows.map(row => row.map(cell => `"${String(cell).replace(/"/g, '""')}"`).join(','))
    ].join('\r\n');

    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    const today = new Date().toISOString().split('T')[0];

    link.href = url;
    link.setAttribute('download', `HRMS_薪資彙總報表_${today}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);

    notify(`已成功匯出 ${filteredReports.length} 筆薪資報表 CSV`);
}
