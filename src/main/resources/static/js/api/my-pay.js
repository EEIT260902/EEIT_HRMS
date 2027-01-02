const MY_PAY_API = '/api/payroll/my-payslips';
let publishedPayslips = [];

document.addEventListener('DOMContentLoaded', loadMyPayslips);

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

function fmtMoney(val) {
    return 'NT$ ' + Number(val || 0).toLocaleString('zh-TW', { maximumFractionDigits: 0 });
}

// 直接向後端查詢當前真實登入員工的「已發布」薪資單
async function loadMyPayslips() {
    try {
        const res = await HrmsCommon.apiFetch(MY_PAY_API);
        publishedPayslips = Array.isArray(res) ? res : (res.data || []);
        renderMyTable(publishedPayslips);
    } catch (err) {
        if (err.status === 403) {
            document.getElementById('myPayslipTableBody').innerHTML =
                `<tr><td colspan="7" class="text-center text-danger fw-bold py-4">🛡️ HTTP 403 禁止存取：${err.message}</td></tr>`;
            notify(`🛡️ HTTP 403 攔截：${err.message}`, true);
            return;
        }
        notify(err.message || '讀取個人薪資單失敗', true);
    }
}

// 測試越權或管理員存取攔截
async function testForbiddenAccess(role, targetEmpId) {
    let url = `${MY_PAY_API}?role=${encodeURIComponent(role)}`;
    if (targetEmpId) url += `&targetEmpId=${encodeURIComponent(targetEmpId)}`;
    try {
        await HrmsCommon.apiFetch(url);
        notify('警告：未觸發 403 攔截，請檢查後端權限設定', true);
    } catch (err) {
        if (err.status === 403) {
            notify(`🛡️ HTTP 403 攔截成功：${err.message}`, true);
        } else {
            notify(err.message, true);
        }
    }
}

function renderMyTable(list) {
    const tbody = document.getElementById('myPayslipTableBody');
    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-muted py-4">目前尚無已正式發布的個人薪資單（草稿或他人單據不可見）</td></tr>`;
        return;
    }

    tbody.innerHTML = list.map(s => `
        <tr>
            <td>週期 #${s.periodId}</td>
            <td><span class="badge bg-light text-dark border">v${s.revisionNo}</span></td>
            <td>${fmtMoney(s.grossAmount)}</td>
            <td class="text-danger">${fmtMoney(s.deductionAmount)}</td>
            <td class="fw-bold text-success">${fmtMoney(s.netAmount)}</td>
            <td>${s.publishedAt ? s.publishedAt.replace('T', ' ').substring(0, 16) : '—'}</td>
            <td class="text-end">
                <button type="button" class="btn btn-sm btn-outline-primary" onclick="viewMyPayslipDetail(${s.payslipId})">檢視明細</button>
            </td>
        </tr>
    `).join('');
}

function filterMyPayslips() {
    const kw = document.getElementById('searchMonthInput').value.trim();
    renderMyTable(publishedPayslips.filter(s => !kw || String(s.periodId).includes(kw)));
}

function viewMyPayslipDetail(id) {
    const s = publishedPayslips.find(x => x.payslipId === id);
    if (!s) return;

    document.getElementById('myDetailHeading').textContent = `週期 #${s.periodId} 電子薪資單明細 (v${s.revisionNo})`;
    document.getElementById('myGross').textContent = fmtMoney(s.grossAmount);
    document.getElementById('myDeduction').textContent = fmtMoney(s.deductionAmount);
    document.getElementById('myNet').textContent = fmtMoney(s.netAmount);

    const tbody = document.getElementById('myDetailItemsBody');
    tbody.innerHTML = (s.items || []).map(it => `
        <tr>
            <td><code>${it.componentCodeSnapshot}</code></td>
            <td>${it.componentNameSnapshot}</td>
            <td>${it.itemType === 'EARNING' ? '<span class="badge bg-success-subtle text-success">應發項目</span>' : '<span class="badge bg-danger-subtle text-danger">代扣項目</span>'}</td>
            <td class="fw-semibold">${fmtMoney(it.amount)}</td>
            <td class="text-muted small">${it.calculationBasis || '—'}</td>
        </tr>
    `).join('');

    document.getElementById('myDetailCard').hidden = false;
}
