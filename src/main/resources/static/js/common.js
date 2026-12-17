const TDS = {
  user: null,

  async api(url, options = {}) {
    const res = await fetch(url, {
      headers: options.body instanceof FormData ? {} : { 'Content-Type': 'application/json', ...(options.headers || {}) },
      ...options
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.message || 'Có lỗi xảy ra khi xử lý yêu cầu.');
    }
    return data;
  },

  toast(message, type = 'success') {
    let container = document.getElementById('toastContainer');
    if (!container) {
      container = document.createElement('div');
      container.id = 'toastContainer';
      container.className = 'toast-container';
      document.body.appendChild(container);
    }
    const el = document.createElement('div');
    el.className = `toast toast-${type}`;
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => el.remove(), 3500);
  },

  statusBadge(status) {
    const map = {
      'Đã duyệt & Lưu trữ': 'badge-approved',
      'Chờ kiểm duyệt': 'badge-pending',
      'Đang xử lý': 'badge-processing',
      'Yêu cầu chỉnh sửa': 'badge-rejected'
    };
    const cls = map[status] || 'badge-processing';
    return `<span class="badge ${cls}">${this.esc(status)}</span>`;
  },

  esc(str) {
    if (str === null || str === undefined) return '';
    return String(str).replace(/[&<>"']/g, s => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[s]));
  },

  openModal(id) {
    document.getElementById(id)?.classList.add('open');
  },

  closeModal(id) {
    document.getElementById(id)?.classList.remove('open');
  },

  async initLayout(pageTitle, allowedRoles = []) {
    try {
      const res = await this.api('/api/auth/me');
      this.user = res.user;
    } catch {
      window.location.href = '/login';
      return null;
    }

    if (allowedRoles.length > 0 && !allowedRoles.includes(this.user.role)) {
      this.toast('Bạn không có quyền truy cập trang này!', 'error');
      const fallback = { MANAGER: '/stats', ADMIN: '/accounts', STAFF: '/records' }[this.user.role] || '/login';
      setTimeout(() => window.location.href = fallback, 700);
      return null;
    }

    const roleMenus = {
      STAFF: [
        { href: '/records', label: 'Quản lý hồ sơ' },
        { href: '/digitize', label: 'Quản lý số hóa tài liệu' },
        { href: '/review', label: 'Kiểm duyệt hồ sơ' }
      ],
      MANAGER: [
        { href: '/stats', label: 'Thống kê và báo cáo' },
        { href: '/archive', label: 'Quản lý lưu trữ' }
      ],
      ADMIN: [
        { href: '/accounts', label: 'Quản lý tài khoản' },
        { href: '/stats', label: 'Thống kê và báo cáo' },
        { href: '/archive', label: 'Quản lý lưu trữ' },
        { href: '/records', label: 'Quản lý hồ sơ' }
      ]
    };

    const currentPath = window.location.pathname;
    const links = (roleMenus[this.user.role] || []).map(item => `
      <a href="${item.href}" class="nav-link ${currentPath === item.href ? 'active' : ''}">
        <span>•</span> ${item.label}
      </a>
    `).join('');

    const sidebar = document.getElementById('sidebar');
    if (sidebar) {
      sidebar.innerHTML = `
        <div class="sidebar-brand">
          <div class="brand-logo">TDS</div>
          <div>
            <div class="brand-title">Hồ sơ Số hóa TDS</div>
            <div class="brand-sub">Hệ thống Lưu trữ Điện tử</div>
          </div>
        </div>
        <nav class="sidebar-nav">
          <div class="nav-section">Chức năng (${this.user.role})</div>
          ${links}
        </nav>
      `;
    }

    const topbar = document.getElementById('topbar');
    if (topbar) {
      topbar.innerHTML = `
        <div class="topbar-title">${this.esc(pageTitle)}</div>
        <div class="topbar-user">
          <div class="user-info">
            <div class="user-name">${this.esc(this.user.fullName)}</div>
            <span class="user-role">${this.esc(this.user.role)}</span>
          </div>
          <button class="btn btn-outline btn-sm" onclick="TDS.confirmLogout()">Đăng xuất</button>
        </div>
      `;
    }

    if (!document.getElementById('logoutModal')) {
      const m = document.createElement('div');
      m.id = 'logoutModal';
      m.className = 'modal-backdrop';
      m.innerHTML = `
        <div class="modal">
          <div class="modal-header">
            <div class="modal-title">Xác nhận đăng xuất</div>
            <button class="modal-close" onclick="TDS.closeModal('logoutModal')">&times;</button>
          </div>
          <div class="modal-body">Bạn có chắc chắn muốn đăng xuất khỏi phiên làm việc hiện tại?</div>
          <div class="modal-footer">
            <button class="btn btn-outline" onclick="TDS.closeModal('logoutModal')">Hủy</button>
            <button class="btn btn-danger" onclick="TDS.logout()">Đăng xuất</button>
          </div>
        </div>
      `;
      document.body.appendChild(m);
    }

    return this.user;
  },

  confirmLogout() {
    this.openModal('logoutModal');
  },

  async logout() {
    await this.api('/api/auth/logout', { method: 'POST' });
    window.location.href = '/login';
  }
};
