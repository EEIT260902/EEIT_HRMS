const SETTING_API = '/api/payroll/insurance-settings';
let savedSettings = [];

document.addEventListener('DOMContentLoaded', async () => {
    await loadSettings();
    recalculatePreview();
});

function notify(msg, isError = false) {
    if (typeof HrmsCommon !== 'undefined' && HrmsCommon.showToast) {
        HrmsCommon.showToast(msg, isError ? 'danger' : 'success');
    } else {
        alert(msg);
    }
}

async function loadSettings() {
    try {
        const res = await HrmsCommon.apiFetch(SETTING_API);
        savedSettings = Array.isArray(res) ? res : (res.data || []);
        onEmployeeChange();
    } catch (err) {
        console.error(err);
    }
}

function onEmployeeChange() {
    const empId = Number(document.getElementById('employeeId').value);
    const existing = savedSettings.find(s => s.employeeId === empId);
    if (existing) {
        document.getElementById('insuredSalary').value = existing.insuredSalary;
        document.getElementById('dependentsCount').value = existing.dependentsCount;
        document.getElementById('voluntaryPensionRate').value = existing.voluntaryPensionRate;
    } else {
        document.getElementById('insuredSalary').value = 58400;
        document.getElementById('dependentsCount').value = 0;
        document.getElementById('voluntaryPensionRate').value = 0;
    }
    recalculatePreview();
}

function recalculatePreview() {
    const salary = parseFloat(document.getElementById('insuredSalary').value) || 0;
    const rawDeps = parseInt(document.getElementById('dependentsCount').value) || 0;
    const ratePct = parseFloat(document.getElementById('voluntaryPensionRate').value) || 0;

    const billableDeps = Math.min(Math.max(rawDeps, 0), 3);

    const laborFee = Math.round(salary * 0.115 * 0.20);
    const healthFee = Math.round(salary * 0.0517 * 0.30 * (1 + billableDeps));
    const pensionFee = Math.round(salary * (ratePct / 100));
    const total = laborFee + healthFee + pensionFee;

    document.getElementById('previewLabor').textContent = `NT$ ${laborFee.toLocaleString('zh-TW')}`;
    document.getElementById('previewHealth').textContent = `NT$ ${healthFee.toLocaleString('zh-TW')} (${1 + billableDeps} 人份)`;
    document.getElementById('previewPension').textContent = `NT$ ${pensionFee.toLocaleString('zh-TW')} (${ratePct}%)`;
    document.getElementById('previewTotal').textContent = `NT$ ${total.toLocaleString('zh-TW')}`;
}

async function saveInsuranceSetting(event) {
    event.preventDefault();
    const payload = {
        employeeId: Number(document.getElementById('employeeId').value),
        insuredSalary: parseFloat(document.getElementById('insuredSalary').value),
        dependentsCount: parseInt(document.getElementById('dependentsCount').value),
        voluntaryPensionRate: parseFloat(document.getElementById('voluntaryPensionRate').value)
    };
    await sendSettingRequest(payload);
}

async function testBackendValidation() {
    const badPayload = {
        employeeId: Number(document.getElementById('employeeId').value),
        insuredSalary: 58400,
        dependentsCount: 5,
        voluntaryPensionRate: 10.0
    };
    await sendSettingRequest(badPayload);
}

async function sendSettingRequest(payload) {
    try {
        const result = await HrmsCommon.apiFetch(SETTING_API, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        notify(result.message || '保費設定儲存成功');
        loadSettings();
    } catch (err) {
        notify('後端驗證攔截：' + (err.message || '參數超過法規上限！'), true);
    }
}
