const HrmsCommon = (() => {
    const SIDEBAR_STORAGE_KEY = 'hrms_sidebar_collapsed';
    let dynamicKeyTimer = null;
    let pendingAuthCallback = null;

    let avatarState = {
        uploadUrl: '/api/common/avatar/me',
        deleteUrl: '/api/common/avatar/me',
        onSaved: null,
        image: null,
        zoom: 1,
        offsetX: 0,
        offsetY: 0,
        dragging: false,
        lastX: 0,
        lastY: 0
    };

    function escapeHtml(str) {
        return String(str ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function getCsrfHeaders() {
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        const headerMeta = document.querySelector('meta[name="_csrf_header"]');
        if (tokenMeta && headerMeta && tokenMeta.content && headerMeta.content) {
            return { [headerMeta.content]: tokenMeta.content };
        }
        return {};
    }

    async function apiFetch(url, options = {}) {
        const headers = {
            'Accept': 'application/json',
            ...getCsrfHeaders(),
            ...(options.headers || {})
        };
        if (options.body && !(options.body instanceof FormData) && !headers['Content-Type']) {
            headers['Content-Type'] = 'application/json';
        }
        const response = await fetch(url, {
            credentials: 'same-origin',
            ...options,
            headers
        });

        if (response.redirected && (response.url.includes('/login') || response.url.includes('/admin/login'))) {
            window.location.href = response.url;
            throw new Error('登入時效已過期，請重新登入');
        }

        const contentType = response.headers.get('content-type') || '';
        const payload = contentType.includes('application/json')
            ? await response.json()
            : { message: await response.text() };

        if (!response.ok) {
            const msg = payload?.message || `系統處理失敗 (${response.status})`;
            const err = new Error(msg);
            err.status = response.status;
            err.errors = payload?.errors || null;
            throw err;
        }
        return payload;
    }

    function showToast(message, type = 'success') {
        const container = document.getElementById('hrmsToastContainer');
        if (!container) {
            alert(message);
            return;
        }
        const bgClass = type === 'danger' || type === 'error'
            ? 'text-bg-danger'
            : (type === 'warning' ? 'text-bg-warning' : 'text-bg-success');

        const toastEl = document.createElement('div');
        toastEl.className = `toast align-items-center ${bgClass} border-0`;
        toastEl.setAttribute('role', 'alert');
        toastEl.innerHTML = `
            <div class="d-flex">
                <div class="toast-body fw-medium"></div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
            </div>
        `;
        toastEl.querySelector('.toast-body').textContent = message;
        container.appendChild(toastEl);
        const toast = new bootstrap.Toast(toastEl, { delay: 3800 });
        toastEl.addEventListener('hidden.bs.toast', () => toastEl.remove());
        toast.show();
    }

    function authorizeWithDynamicKey(actionSummary, onAuthorized) {
        const modalEl = document.getElementById('dynamicKeyAuthModal');
        if (!modalEl) return;

        pendingAuthCallback = onAuthorized;
        if (dynamicKeyTimer) {
            clearInterval(dynamicKeyTimer);
            dynamicKeyTimer = null;
        }

        document.getElementById('dkActionSummary').textContent = actionSummary || '權限設定變更';
        document.getElementById('dkInputCode').value = '';
        document.getElementById('dkIssuedBox').classList.add('d-none');
        document.getElementById('dkCountdown').textContent = '';

        bootstrap.Modal.getOrCreateInstance(modalEl).show();
    }

    function initDynamicKeyModal() {
        const modalEl = document.getElementById('dynamicKeyAuthModal');
        if (!modalEl) return;

        const issueBtn = document.getElementById('dkIssueBtn');
        const fillBtn = document.getElementById('dkQuickFillBtn');
        const form = document.getElementById('dynamicKeyAuthForm');
        const codeDisplay = document.getElementById('dkIssuedCode');
        const issuedBox = document.getElementById('dkIssuedBox');
        const countdownEl = document.getElementById('dkCountdown');
        const inputEl = document.getElementById('dkInputCode');

        issueBtn.addEventListener('click', async () => {
            try {
                const summary = document.getElementById('dkActionSummary').textContent;
                const res = await apiFetch('/api/admin/security/dynamic-key', {
                    method: 'POST',
                    body: JSON.stringify({ actionSummary: summary })
                });
                const { dynamicKey, ttlSeconds } = res.data;
                codeDisplay.textContent = dynamicKey;
                issuedBox.classList.remove('d-none');

                let remain = Number(ttlSeconds) || 90;
                countdownEl.textContent = `有效時間剩餘 ${remain} 秒`;
                if (dynamicKeyTimer) clearInterval(dynamicKeyTimer);
                dynamicKeyTimer = setInterval(() => {
                    remain -= 1;
                    if (remain <= 0) {
                        clearInterval(dynamicKeyTimer);
                        countdownEl.textContent = '金鑰已逾時，請重新取得';
                        issuedBox.classList.add('opacity-50');
                    } else {
                        issuedBox.classList.remove('opacity-50');
                        countdownEl.textContent = `有效時間剩餘 ${remain} 秒`;
                    }
                }, 1000);
            } catch (err) {
                showToast(err.message, 'danger');
            }
        });

        fillBtn.addEventListener('click', () => {
            inputEl.value = codeDisplay.textContent.trim();
            inputEl.focus();
        });

        form.addEventListener('submit', async (e) => {
            e.preventDefault();
            const key = inputEl.value.trim();
            if (!key) {
                showToast('請輸入動態授權金鑰', 'warning');
                return;
            }
            if (!pendingAuthCallback) return;

            try {
                await pendingAuthCallback(key);
                if (dynamicKeyTimer) clearInterval(dynamicKeyTimer);
                bootstrap.Modal.getInstance(modalEl)?.hide();
            } catch (err) {
                showToast(err.message, 'danger');
            }
        });
    }

    function drawAvatarCanvas(fallbackChar = '員') {
        const canvas = document.getElementById('avatarCropCanvas');
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        const size = canvas.width;
        ctx.clearRect(0, 0, size, size);

        if (!avatarState.image) {
            const isObsidian = document.body.classList.contains('theme-admin-obsidian');
            ctx.fillStyle = isObsidian ? '#2D323D' : '#DFC5B3';
            ctx.fillRect(0, 0, size, size);
            ctx.fillStyle = isObsidian ? '#EAB392' : '#3D261B';
            ctx.font = 'bold 96px "Noto Sans TC", sans-serif';
            ctx.textAlign = 'center';
            ctx.textBaseline = 'middle';
            ctx.fillText((fallbackChar || '員').slice(0, 1), size / 2, size / 2);
            return;
        }

        const img = avatarState.image;
        const baseScale = Math.max(size / img.width, size / img.height);
        const scale = baseScale * avatarState.zoom;
        const drawW = img.width * scale;
        const drawH = img.height * scale;
        const x = (size - drawW) / 2 + avatarState.offsetX;
        const y = (size - drawH) / 2 + avatarState.offsetY;

        ctx.drawImage(img, x, y, drawW, drawH);
    }

    function openAvatarViewer(opts = {}) {
        const modalEl = document.getElementById('avatarViewerModal');
        if (!modalEl) return;

        const name = opts.name || '同仁';
        const url = opts.url || '';
        const fallbackChar = (opts.fallbackChar || name || '員').slice(0, 1);

        document.getElementById('avatarViewerTitle').textContent = opts.title || `頭像檢視 - ${name}`;
        const imgEl = document.getElementById('avatarViewerImg');
        const fallbackEl = document.getElementById('avatarViewerFallback');

        if (url) {
            imgEl.src = url;
            imgEl.classList.remove('d-none');
            fallbackEl.classList.add('d-none');
        } else {
            imgEl.src = '';
            imgEl.classList.add('d-none');
            fallbackEl.textContent = fallbackChar;
            fallbackEl.classList.remove('d-none');
        }

        bootstrap.Modal.getOrCreateInstance(modalEl).show();
    }

    function openAvatarEditor(opts = {}) {
        const modalEl = document.getElementById('avatarEditorModal');
        if (!modalEl) return;

        avatarState.uploadUrl = opts.uploadUrl || '/api/common/avatar/me';
        avatarState.deleteUrl = opts.deleteUrl || '/api/common/avatar/me';
        avatarState.onSaved = opts.onSaved || (() => setTimeout(() => window.location.reload(), 450));
        avatarState.image = null;
        avatarState.zoom = 1;
        avatarState.offsetX = 0;
        avatarState.offsetY = 0;
        avatarState.fallbackChar = opts.fallbackChar || '員';

        document.getElementById('avatarEditorTitle').textContent = opts.title || '編輯個人頭像';
        document.getElementById('avatarFileInput').value = '';
        const zoomInput = document.getElementById('avatarZoomRange');
        zoomInput.value = '1';
        zoomInput.disabled = true;

        const removeBtn = document.getElementById('avatarRemoveBtn');
        removeBtn.classList.toggle('d-none', !opts.currentUrl);

        if (opts.currentUrl) {
            const existingImg = new Image();
            existingImg.onload = () => {
                avatarState.image = existingImg;
                drawAvatarCanvas(avatarState.fallbackChar);
            };
            existingImg.onerror = () => drawAvatarCanvas(avatarState.fallbackChar);
            existingImg.src = opts.currentUrl;
        } else {
            drawAvatarCanvas(avatarState.fallbackChar);
        }

        bootstrap.Modal.getOrCreateInstance(modalEl).show();
    }

    function initAvatarEditorModal() {
        const modalEl = document.getElementById('avatarEditorModal');
        if (!modalEl) return;

        const fileInput = document.getElementById('avatarFileInput');
        const zoomInput = document.getElementById('avatarZoomRange');
        const stage = document.getElementById('avatarCropStage');
        const saveBtn = document.getElementById('avatarSaveBtn');
        const removeBtn = document.getElementById('avatarRemoveBtn');
        const canvas = document.getElementById('avatarCropCanvas');

        fileInput.addEventListener('change', () => {
            const file = fileInput.files && fileInput.files[0];
            if (!file) return;
            if (!file.type.startsWith('image/')) {
                showToast('請選擇圖片格式檔案', 'warning');
                return;
            }
            const reader = new FileReader();
            reader.onload = () => {
                const img = new Image();
                img.onload = () => {
                    avatarState.image = img;
                    avatarState.zoom = 1;
                    avatarState.offsetX = 0;
                    avatarState.offsetY = 0;
                    zoomInput.value = '1';
                    zoomInput.disabled = false;
                    drawAvatarCanvas(avatarState.fallbackChar);
                };
                img.src = reader.result;
            };
            reader.readAsDataURL(file);
        });

        zoomInput.addEventListener('input', () => {
            avatarState.zoom = parseFloat(zoomInput.value) || 1;
            drawAvatarCanvas(avatarState.fallbackChar);
        });

        const startDrag = (clientX, clientY) => {
            if (!avatarState.image) return;
            avatarState.dragging = true;
            avatarState.lastX = clientX;
            avatarState.lastY = clientY;
        };
        const moveDrag = (clientX, clientY) => {
            if (!avatarState.dragging || !avatarState.image) return;
            avatarState.offsetX += (clientX - avatarState.lastX);
            avatarState.offsetY += (clientY - avatarState.lastY);
            avatarState.lastX = clientX;
            avatarState.lastY = clientY;
            drawAvatarCanvas(avatarState.fallbackChar);
        };
        const endDrag = () => { avatarState.dragging = false; };

        stage.addEventListener('mousedown', e => startDrag(e.clientX, e.clientY));
        window.addEventListener('mousemove', e => moveDrag(e.clientX, e.clientY));
        window.addEventListener('mouseup', endDrag);

        stage.addEventListener('touchstart', e => {
            if (e.touches[0]) startDrag(e.touches[0].clientX, e.touches[0].clientY);
        }, { passive: true });
        stage.addEventListener('touchmove', e => {
            if (e.touches[0]) moveDrag(e.touches[0].clientX, e.touches[0].clientY);
        }, { passive: true });
        stage.addEventListener('touchend', endDrag);

        saveBtn.addEventListener('click', () => {
            if (!fileInput.files || !fileInput.files[0]) {
                showToast('請先選擇要上傳的圖片檔案', 'warning');
                return;
            }
            canvas.toBlob(async (blob) => {
                if (!blob) return;
                const formData = new FormData();
                formData.append('file', blob, 'avatar.png');
                try {
                    const res = await apiFetch(avatarState.uploadUrl, {
                        method: 'POST',
                        body: formData
                    });
                    showToast(res.message);
                    bootstrap.Modal.getInstance(modalEl)?.hide();
                    if (avatarState.onSaved) avatarState.onSaved(res.data?.avatarUrl);
                } catch (err) {
                    showToast(err.message, 'danger');
                }
            }, 'image/png', 0.92);
        });

        removeBtn.addEventListener('click', async () => {
            if (!confirm('確定要移除目前頭像並恢復預設顯示嗎？')) return;
            try {
                const res = await apiFetch(avatarState.deleteUrl, { method: 'DELETE' });
                showToast(res.message);
                bootstrap.Modal.getInstance(modalEl)?.hide();
                if (avatarState.onSaved) avatarState.onSaved(null);
            } catch (err) {
                showToast(err.message, 'danger');
            }
        });
    }

    function validateEmployeeFields({ employeeNo, fullName, email, phone, cardUid }) {
        if (employeeNo && !/^\d+$/.test(employeeNo.trim())) {
            return '員工編號僅限純數字格式';
        }
        if (!fullName || fullName.trim().length < 2) {
            return '員工姓名請至少輸入 2 個字元';
        }
        if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
            return '電子郵件格式不正確，請重新確認';
        }
        if (phone && !/^[0-9+\-\s()]{7,30}$/.test(phone.trim())) {
            return '聯絡電話格式不正確';
        }
        if (cardUid && !/^[A-Za-z0-9_-]{4,50}$/.test(cardUid.trim())) {
            return '門禁卡號僅限 4 至 50 碼英數字、連字號或底線';
        }
        return null;
    }

    function validateUsername(username) {
        if (!username || !/^[A-Za-z0-9_.-]{3,50}$/.test(username.trim())) {
            return '帳號名稱僅限 3 至 50 碼英數字、句點、連字號或底線';
        }
        return null;
    }

    function initLoginPortalHelpers() {
        const userInput = document.getElementById('username');
        const pwdInput = document.getElementById('password');
        const loginForm = document.getElementById('loginForm');

        if (loginForm && userInput && pwdInput) {
            loginForm.addEventListener('submit', e => {
                const u = userInput.value.trim();
                const p = pwdInput.value.trim();
                if (!u || !p) {
                    e.preventDefault();
                    alert('請輸入帳號與密碼');
                    return;
                }
                const errMsg = validateUsername(u);
                if (errMsg) {
                    e.preventDefault();
                    alert(errMsg);
                }
            });
        }
    }

    function bindFormValidation(root = document) {
        root.querySelectorAll('form.needs-validation').forEach(form => {
            form.addEventListener('submit', event => {
                if (!form.checkValidity()) {
                    event.preventDefault();
                    event.stopPropagation();
                }
                form.classList.add('was-validated');
            });
        });
    }

    function initSidebarToggle() {
        const toggleButtons = document.querySelectorAll('#sidebarToggleBtn, .js-sidebar-toggle');
        const sidebar = document.getElementById('hrmsSidebar');
        const backdrop = document.getElementById('hrmsSidebarBackdrop');
        if (!toggleButtons.length || !sidebar) return;

        const closeMobileSidebar = () => {
            sidebar.classList.remove('show');
            if (backdrop) backdrop.classList.remove('show');
        };

        toggleButtons.forEach(btn => {
            btn.addEventListener('click', () => {
                if (window.innerWidth >= 992) {
                    const collapsed = document.body.classList.toggle('sidebar-collapsed');
                    try {
                        localStorage.setItem(SIDEBAR_STORAGE_KEY, collapsed ? '1' : '0');
                    } catch (e) {}
                    window.dispatchEvent(new Event('resize'));
                    setTimeout(() => window.dispatchEvent(new Event('resize')), 240);
                } else {
                    sidebar.classList.toggle('show');
                    if (backdrop) backdrop.classList.toggle('show');
                }
            });
        });

        if (backdrop) {
            backdrop.addEventListener('click', closeMobileSidebar);
        }
    }

    function updateLiveTaipeiClock() {
        const clocks = document.querySelectorAll('.js-live-clock');
        if (!clocks.length) return;
        let timeStr;
        try {
            timeStr = new Intl.DateTimeFormat('zh-TW', {
                timeZone: 'Asia/Taipei',
                hour: '2-digit',
                minute: '2-digit',
                second: '2-digit',
                hour12: false
            }).format(new Date());
        } catch (err) {
            const now = new Date();
            timeStr = [now.getHours(), now.getMinutes(), now.getSeconds()]
                .map(n => String(n).padStart(2, '0')).join(':');
        }
        clocks.forEach(el => { el.textContent = timeStr; });
    }

    function initNavGroups() {
        document.querySelectorAll('.hrms-nav-group').forEach(group => {
            const groupKey = group.dataset.groupKey;
            const toggleBtn = group.querySelector('.hrms-nav-group-toggle');
            const hasActiveLink = !!group.querySelector('.hrms-nav-link.active');

            if (hasActiveLink) {
                group.classList.remove('group-collapsed');
            } else if (groupKey) {
                try {
                    if (sessionStorage.getItem('hrms_nav_grp_' + groupKey) === 'collapsed') {
                        group.classList.add('group-collapsed');
                    }
                } catch (e) {}
            }

            if (toggleBtn) {
                toggleBtn.addEventListener('click', () => {
                    const collapsed = group.classList.toggle('group-collapsed');
                    if (groupKey) {
                        try {
                            sessionStorage.setItem('hrms_nav_grp_' + groupKey, collapsed ? 'collapsed' : 'open');
                        } catch (e) {}
                    }
                });
            }
        });
    }

    function openChangePasswordModal() {
        const modalEl = document.getElementById('changePasswordModal');
        if (!modalEl) return;
        const form = document.getElementById('changePasswordForm');
        if (form) form.reset();
        bootstrap.Modal.getOrCreateInstance(modalEl).show();
    }

    function initChangePasswordModal() {
        const form = document.getElementById('changePasswordForm');
        const modalEl = document.getElementById('changePasswordModal');
        if (!form || !modalEl) return;

        if (modalEl.dataset.forceChange === 'true') {
            bootstrap.Modal.getOrCreateInstance(modalEl, {
                backdrop: 'static',
                keyboard: false
            }).show();
        }

        form.addEventListener('submit', async (e) => {
            e.preventDefault();
            const currentPassword = document.getElementById('cpCurrentPassword').value;
            const newPassword = document.getElementById('cpNewPassword').value;
            const confirmPassword = document.getElementById('cpConfirmPassword').value;

            if (!currentPassword || !newPassword || !confirmPassword) {
                showToast('請完整填寫目前密碼與新密碼欄位', 'warning');
                return;
            }
            if (newPassword.length < 6) {
                showToast('新密碼長度至少需 6 個字元', 'warning');
                return;
            }
            if (newPassword !== confirmPassword) {
                showToast('新密碼與確認新密碼不一致', 'warning');
                return;
            }

            try {
                const res = await apiFetch('/api/common/password/change', {
                    method: 'POST',
                    body: JSON.stringify({ currentPassword, newPassword, confirmPassword })
                });
                modalEl.dataset.forceChange = 'false';
                document.getElementById('cpForceNotice')?.classList.add('d-none');
                document.getElementById('cpCloseBtn')?.classList.remove('d-none');
                document.getElementById('cpCancelBtn')?.classList.remove('d-none');
                showToast(res.message);
                form.reset();
                bootstrap.Modal.getInstance(modalEl)?.hide();
            } catch (err) {
                showToast(err.message, 'danger');
            }
        });
    }

    function initNotificationCenter() {
        const root = document.getElementById('hrmsNotifRoot');
        if (!root) return;

        const userId = root.dataset.userid || '0';
        const storageKey = `hrms_notif_read_${userId}`;
        const badge = document.getElementById('hrmsNotifBadge');
        const markAllBtn = document.getElementById('hrmsNotifMarkAllBtn');
        const items = Array.from(root.querySelectorAll('.hrms-notif-item[data-notifid]'));

        const loadReadSet = () => {
            try {
                const raw = localStorage.getItem(storageKey);
                return new Set(raw ? JSON.parse(raw) : []);
            } catch (e) {
                return new Set();
            }
        };

        const saveReadSet = (set) => {
            try {
                localStorage.setItem(storageKey, JSON.stringify(Array.from(set).slice(-100)));
            } catch (e) {}
        };

        const syncUi = () => {
            const readSet = loadReadSet();
            let unreadCount = 0;
            items.forEach(item => {
                const isRead = readSet.has(item.dataset.notifid);
                item.classList.toggle('is-unread', !isRead);
                if (!isRead) unreadCount += 1;
            });
            if (badge) {
                badge.textContent = String(unreadCount);
                badge.classList.toggle('d-none', unreadCount === 0);
            }
            if (markAllBtn) {
                markAllBtn.classList.toggle('d-none', unreadCount === 0);
            }
        };

        items.forEach(item => {
            item.addEventListener('click', () => {
                const readSet = loadReadSet();
                readSet.add(item.dataset.notifid);
                saveReadSet(readSet);
            });
        });

        if (markAllBtn) {
            markAllBtn.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                const readSet = loadReadSet();
                items.forEach(item => readSet.add(item.dataset.notifid));
                saveReadSet(readSet);
                syncUi();
            });
        }

        syncUi();
    }

    document.addEventListener('DOMContentLoaded', () => {
        initSidebarToggle();
        initNavGroups();
        updateLiveTaipeiClock();
        setInterval(updateLiveTaipeiClock, 1000);
        bindFormValidation();
        initLoginPortalHelpers();
        initDynamicKeyModal();
        initAvatarEditorModal();
        initChangePasswordModal();
        initNotificationCenter();
    });

    return {
        escapeHtml,
        getCsrfHeaders,
        apiFetch,
        showToast,
        bindFormValidation,
        validateEmployeeFields,
        validateUsername,
        authorizeWithDynamicKey,
        openAvatarViewer,
        openAvatarEditor,
        openChangePasswordModal
    };
})();
