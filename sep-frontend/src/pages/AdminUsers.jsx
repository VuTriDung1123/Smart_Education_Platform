import { useCallback, useEffect, useRef, useState } from 'react';
import {
    FaChalkboardTeacher, FaFileExcel, FaKey, FaSearch, FaTimes, FaUserGraduate, FaUsers
} from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import adminAcademicService from '../services/adminAcademicService';
import userService from '../services/userService';

const EMPTY_CREATE = {
    username: '', password: '', fullName: '', email: '', role: 'STUDENT',
    studentCode: '', lecturerCode: '', departmentId: '', degree: 'Thạc sĩ', phone: ''
};

export default function AdminUsers() {
    const toast = useToast();
    const [users, setUsers] = useState([]);
    const [departments, setDepartments] = useState([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState('');
    const [roleFilter, setRoleFilter] = useState('ALL');
    const [statusFilter, setStatusFilter] = useState('ALL');

    const [isModalOpen, setIsModalOpen] = useState(false);
    const [formData, setFormData] = useState(EMPTY_CREATE);

    const [isEditModalOpen, setIsEditModalOpen] = useState(false);
    const [editUserId, setEditUserId] = useState(null);
    const [editFormData, setEditFormData] = useState({
        fullName: '', email: '', status: 'ACTIVE', role: 'STUDENT',
        studentCode: '', lecturerCode: '', departmentId: '', degree: '', phone: ''
    });

    const [resetModalUser, setResetModalUser] = useState(null);
    const [resetNewPass, setResetNewPass] = useState('');
    const [importResult, setImportResult] = useState(null);
    const fileInputRef = useRef(null);

    const loadData = useCallback(async () => {
        try {
            const [uData, dData] = await Promise.all([
                userService.getAllUsers(),
                adminAcademicService.getDepartments()
            ]);
            setUsers(uData);
            setDepartments(dData);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể tải danh sách người dùng'));
        } finally {
            setLoading(false);
        }
    }, [toast]);

    useEffect(() => {
        loadData();
    }, [loadData]);

    const handleFileUpload = async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        try {
            setLoading(true);
            const result = await userService.importUsersFromExcel(file);
            setImportResult(result);
            toast.success(result.message || 'Import Excel thành công!');
            await loadData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi Import Excel!'));
        } finally {
            e.target.value = '';
            setLoading(false);
        }
    };

    const handleCreateUser = async (e) => {
        e.preventDefault();
        try {
            const payload = { ...formData, departmentId: formData.departmentId || null };
            await userService.createUser(payload);
            toast.success('Tạo tài khoản thành công!');
            setIsModalOpen(false);
            setFormData(EMPTY_CREATE);
            loadData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tạo tài khoản!'));
        }
    };

    const openEditModal = (user) => {
        setEditUserId(user.id);
        setEditFormData({
            fullName: user.fullName || '',
            email: user.email || '',
            status: user.status || 'ACTIVE',
            role: user.roles?.[0]?.name || 'STUDENT',
            studentCode: user.studentCode || '',
            lecturerCode: user.lecturerCode || '',
            departmentId: user.departmentId || '',
            degree: user.degree || '',
            phone: user.phone || ''
        });
        setIsEditModalOpen(true);
    };

    const handleUpdateUser = async (e) => {
        e.preventDefault();
        try {
            const payload = { ...editFormData, departmentId: editFormData.departmentId || null };
            await userService.updateUser(editUserId, payload);
            toast.success('Cập nhật tài khoản thành công!');
            setIsEditModalOpen(false);
            loadData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi cập nhật tài khoản!'));
        }
    };

    const handleResetPassword = async (e) => {
        e.preventDefault();
        try {
            await userService.resetPassword(resetModalUser.id, resetNewPass);
            toast.success(`Đã đặt lại mật khẩu cho ${resetModalUser.username}!`);
            setResetModalUser(null);
            setResetNewPass('');
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi đặt lại mật khẩu!'));
        }
    };

    const handleDeleteUser = async (user) => {
        if (!window.confirm(`Bạn có chắc chắn muốn xóa tài khoản "${user.username}"?`)) return;
        try {
            await userService.deleteUser(user.id);
            toast.success('Đã xóa tài khoản!');
            loadData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa tài khoản!'));
        }
    };

    const filteredUsers = users.filter((u) => {
        const q = searchTerm.toLowerCase();
        const matchText = !q
            || (u.username || '').toLowerCase().includes(q)
            || (u.fullName || '').toLowerCase().includes(q)
            || (u.email || '').toLowerCase().includes(q)
            || (u.studentCode || '').toLowerCase().includes(q)
            || (u.lecturerCode || '').toLowerCase().includes(q);
        const matchRole = roleFilter === 'ALL' || (u.roles || []).some((r) => r.name === roleFilter);
        const matchStatus = statusFilter === 'ALL' || u.status === statusFilter;
        return matchText && matchRole && matchStatus;
    });

    const totalUsers = users.length;
    const totalStudents = users.filter((u) => u.roles?.some((r) => r.name === 'STUDENT')).length;
    const totalLecturers = users.filter((u) => u.roles?.some((r) => r.name === 'LECTURER')).length;

    return (
        <AdminLayout>
            <div className="fade-in">
                <h2 style={{ color: '#0f172a', marginBottom: '20px', marginTop: 0 }}>Quản lý Tài khoản Người dùng</h2>

                <div className="sep-grid-3" style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '20px', marginBottom: '26px' }}>
                    <div style={{ background: 'linear-gradient(135deg, #2563eb, #1d4ed8)', padding: '22px', borderRadius: '12px', color: 'white', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                        <div><p style={{ margin: 0, opacity: 0.9 }}>Tổng Tài Khoản</p><h2 style={{ margin: '8px 0 0', fontSize: '32px' }}>{totalUsers}</h2></div>
                        <FaUsers size={42} style={{ opacity: 0.45 }} />
                    </div>
                    <div style={{ background: 'linear-gradient(135deg, #16a34a, #15803d)', padding: '22px', borderRadius: '12px', color: 'white', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                        <div><p style={{ margin: 0, opacity: 0.9 }}>Sinh Viên</p><h2 style={{ margin: '8px 0 0', fontSize: '32px' }}>{totalStudents}</h2></div>
                        <FaUserGraduate size={42} style={{ opacity: 0.45 }} />
                    </div>
                    <div style={{ background: 'linear-gradient(135deg, #ea580c, #c2410c)', padding: '22px', borderRadius: '12px', color: 'white', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                        <div><p style={{ margin: 0, opacity: 0.9 }}>Giảng Viên</p><h2 style={{ margin: '8px 0 0', fontSize: '32px' }}>{totalLecturers}</h2></div>
                        <FaChalkboardTeacher size={42} style={{ opacity: 0.45 }} />
                    </div>
                </div>

                {importResult && (
                    <div className="sep-card" style={{ marginBottom: '18px', borderLeft: '4px solid #16a34a', backgroundColor: '#f0fdf4' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                            <strong>{importResult.message}</strong>
                            <button onClick={() => setImportResult(null)} style={{ background: 'none', border: 'none', cursor: 'pointer', color: '#475569' }}><FaTimes /></button>
                        </div>
                        {importResult.errors?.length > 0 && (
                            <ul style={{ margin: '8px 0 0', paddingLeft: '20px', fontSize: '13px', color: '#b91c1c' }}>
                                {importResult.errors.slice(0, 10).map((err, i) => <li key={i}>{err}</li>)}
                            </ul>
                        )}
                    </div>
                )}

                <div className="sep-card">
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px', marginBottom: '18px' }}>
                        <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', alignItems: 'center' }}>
                            <div style={{ position: 'relative' }}>
                                <FaSearch style={{ position: 'absolute', top: '50%', left: '12px', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                                <input
                                    className="sep-input"
                                    placeholder="Tìm username, tên, email, MSSV..."
                                    value={searchTerm}
                                    onChange={(e) => setSearchTerm(e.target.value)}
                                    style={{ paddingLeft: '36px', width: '260px' }}
                                />
                            </div>
                            <select className="sep-select" value={roleFilter} onChange={(e) => setRoleFilter(e.target.value)} style={{ width: '150px' }}>
                                <option value="ALL">Tất cả Vai trò</option>
                                <option value="STUDENT">Sinh viên</option>
                                <option value="LECTURER">Giảng viên</option>
                                <option value="ADMIN">Quản trị viên</option>
                            </select>
                            <select className="sep-select" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} style={{ width: '155px' }}>
                                <option value="ALL">Tất cả Trạng thái</option>
                                <option value="ACTIVE">Đang hoạt động</option>
                                <option value="INACTIVE">Đã khóa</option>
                            </select>
                        </div>

                        <div style={{ display: 'flex', gap: '10px' }}>
                            <input type="file" accept=".xlsx" style={{ display: 'none' }} ref={fileInputRef} onChange={handleFileUpload} />
                            <button className="sep-btn" onClick={() => fileInputRef.current?.click()} style={{ backgroundColor: '#16a34a', color: 'white' }}>
                                <FaFileExcel /> Import Excel
                            </button>
                            <button className="sep-btn" onClick={() => { setFormData(EMPTY_CREATE); setIsModalOpen(true); }} style={{ backgroundColor: '#2563eb', color: 'white' }}>
                                + Thêm tài khoản
                            </button>
                        </div>
                    </div>

                    {loading ? (
                        <p style={{ textAlign: 'center', color: '#64748b' }}>Đang tải dữ liệu...</p>
                    ) : (
                        <div className="sep-table-wrap">
                            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#f8fafc', borderBottom: '2px solid #e2e8f0' }}>
                                        <th style={{ padding: '12px' }}>STT</th>
                                        <th style={{ padding: '12px' }}>Tài khoản</th>
                                        <th style={{ padding: '12px' }}>Họ và tên / Email</th>
                                        <th style={{ padding: '12px' }}>Mã SV / GV &amp; Khoa</th>
                                        <th style={{ padding: '12px' }}>Vai trò</th>
                                        <th style={{ padding: '12px' }}>Trạng thái</th>
                                        <th style={{ padding: '12px', textAlign: 'center' }}>Thao tác</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {filteredUsers.map((user, index) => (
                                        <tr key={user.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                            <td style={{ padding: '12px', color: '#64748b' }}>{index + 1}</td>
                                            <td style={{ padding: '12px', fontWeight: 700, color: '#1d4ed8' }}>{user.username}</td>
                                            <td style={{ padding: '12px' }}>
                                                <div style={{ fontWeight: 600 }}>{user.fullName}</div>
                                                <div style={{ fontSize: '12px', color: '#64748b' }}>{user.email}</div>
                                            </td>
                                            <td style={{ padding: '12px', fontSize: '13px', color: '#475569' }}>
                                                {user.studentCode && <div>MSSV: <strong>{user.studentCode}</strong></div>}
                                                {user.lecturerCode && <div>MGV: <strong>{user.lecturerCode}</strong></div>}
                                                {user.departmentName && <div style={{ fontSize: '12px', color: '#64748b' }}>{user.departmentName}</div>}
                                                {!user.studentCode && !user.lecturerCode && <span style={{ color: '#94a3b8' }}>—</span>}
                                            </td>
                                            <td style={{ padding: '12px' }}>
                                                <span style={{ backgroundColor: '#e2e8f0', color: '#334155', padding: '4px 10px', borderRadius: '16px', fontSize: '12px', fontWeight: 700 }}>
                                                    {(user.roles || []).map((r) => r.name).join(', ') || 'N/A'}
                                                </span>
                                            </td>
                                            <td style={{ padding: '12px' }}>
                                                <span style={{ color: user.status === 'ACTIVE' ? '#16a34a' : '#dc2626', fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: '6px', fontSize: '13px' }}>
                                                    <span style={{ width: '8px', height: '8px', borderRadius: '50%', backgroundColor: user.status === 'ACTIVE' ? '#16a34a' : '#dc2626', display: 'inline-block' }} />
                                                    {user.status === 'ACTIVE' ? 'Hoạt động' : 'Đã khóa'}
                                                </span>
                                            </td>
                                            <td style={{ padding: '12px', textAlign: 'center', whiteSpace: 'nowrap' }}>
                                                <button onClick={() => openEditModal(user)} style={{ background: 'transparent', border: '1px solid #2563eb', color: '#2563eb', padding: '4px 9px', borderRadius: '4px', cursor: 'pointer', marginRight: '5px', fontSize: '12px' }}>Sửa</button>
                                                <button onClick={() => { setResetModalUser(user); setResetNewPass(''); }} title="Đặt lại mật khẩu" style={{ background: 'transparent', border: '1px solid #d97706', color: '#d97706', padding: '4px 8px', borderRadius: '4px', cursor: 'pointer', marginRight: '5px', fontSize: '12px' }}><FaKey /></button>
                                                <button onClick={() => handleDeleteUser(user)} style={{ background: 'transparent', border: '1px solid #dc2626', color: '#dc2626', padding: '4px 9px', borderRadius: '4px', cursor: 'pointer', fontSize: '12px' }}>Xóa</button>
                                            </td>
                                        </tr>
                                    ))}
                                    {filteredUsers.length === 0 && (
                                        <tr><td colSpan="7" style={{ padding: '24px', textAlign: 'center', color: '#94a3b8' }}>Không tìm thấy tài khoản nào phù hợp.</td></tr>
                                    )}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>

                {/* MODAL TẠO TÀI KHOẢN */}
                {isModalOpen && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal">
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '18px' }}>
                                <h3 style={{ margin: 0, color: '#0f172a' }}>Tạo Tài Khoản Mới</h3>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setIsModalOpen(false)} />
                            </div>
                            <form onSubmit={handleCreateUser} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Tên đăng nhập *</label>
                                        <input className="sep-input" value={formData.username} onChange={(e) => setFormData({ ...formData, username: e.target.value })} required />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Mật khẩu * (tối thiểu 6 ký tự)</label>
                                        <input type="password" className="sep-input" minLength={6} value={formData.password} onChange={(e) => setFormData({ ...formData, password: e.target.value })} required />
                                    </div>
                                </div>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Họ và Tên *</label>
                                    <input className="sep-input" value={formData.fullName} onChange={(e) => setFormData({ ...formData, fullName: e.target.value })} required />
                                </div>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Email *</label>
                                        <input type="email" className="sep-input" value={formData.email} onChange={(e) => setFormData({ ...formData, email: e.target.value })} required />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Vai trò *</label>
                                        <select className="sep-select" value={formData.role} onChange={(e) => setFormData({ ...formData, role: e.target.value })}>
                                            <option value="STUDENT">Sinh viên</option>
                                            <option value="LECTURER">Giảng viên</option>
                                            <option value="ADMIN">Quản trị viên</option>
                                        </select>
                                    </div>
                                </div>
                                {formData.role === 'STUDENT' && (
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Mã Sinh Viên (để trống để tự sinh)</label>
                                        <input className="sep-input" value={formData.studentCode} onChange={(e) => setFormData({ ...formData, studentCode: e.target.value })} placeholder="VD: 022205001799" />
                                    </div>
                                )}
                                {formData.role === 'LECTURER' && (
                                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                                        <div>
                                            <label style={{ fontWeight: 600, fontSize: '13px' }}>Khoa công tác</label>
                                            <select className="sep-select" value={formData.departmentId} onChange={(e) => setFormData({ ...formData, departmentId: e.target.value })}>
                                                <option value="">-- Chọn Khoa --</option>
                                                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
                                            </select>
                                        </div>
                                        <div>
                                            <label style={{ fontWeight: 600, fontSize: '13px' }}>Học vị</label>
                                            <input className="sep-input" value={formData.degree} onChange={(e) => setFormData({ ...formData, degree: e.target.value })} placeholder="Thạc sĩ / Tiến sĩ" />
                                        </div>
                                    </div>
                                )}
                                <button type="submit" className="sep-btn" style={{ marginTop: '8px', backgroundColor: '#16a34a', color: 'white', padding: '12px' }}>
                                    Lưu Tài Khoản
                                </button>
                            </form>
                        </div>
                    </div>
                )}

                {/* MODAL SỬA TÀI KHOẢN */}
                {isEditModalOpen && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal">
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '18px' }}>
                                <h3 style={{ margin: 0, color: '#d97706' }}>Cập Nhật Tài Khoản</h3>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setIsEditModalOpen(false)} />
                            </div>
                            <form onSubmit={handleUpdateUser} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Họ và Tên *</label>
                                    <input className="sep-input" value={editFormData.fullName} onChange={(e) => setEditFormData({ ...editFormData, fullName: e.target.value })} required />
                                </div>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Email *</label>
                                    <input type="email" className="sep-input" value={editFormData.email} onChange={(e) => setEditFormData({ ...editFormData, email: e.target.value })} required />
                                </div>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Vai trò</label>
                                        <select className="sep-select" value={editFormData.role} onChange={(e) => setEditFormData({ ...editFormData, role: e.target.value })}>
                                            <option value="STUDENT">Sinh viên</option>
                                            <option value="LECTURER">Giảng viên</option>
                                            <option value="ADMIN">Quản trị viên</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Trạng thái</label>
                                        <select className="sep-select" value={editFormData.status} onChange={(e) => setEditFormData({ ...editFormData, status: e.target.value })}>
                                            <option value="ACTIVE">Đang hoạt động</option>
                                            <option value="INACTIVE">Khóa tài khoản</option>
                                        </select>
                                    </div>
                                </div>
                                {editFormData.role === 'STUDENT' && (
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Mã Sinh Viên</label>
                                        <input className="sep-input" value={editFormData.studentCode} onChange={(e) => setEditFormData({ ...editFormData, studentCode: e.target.value })} />
                                    </div>
                                )}
                                {editFormData.role === 'LECTURER' && (
                                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                                        <div>
                                            <label style={{ fontWeight: 600, fontSize: '13px' }}>Khoa công tác</label>
                                            <select className="sep-select" value={editFormData.departmentId} onChange={(e) => setEditFormData({ ...editFormData, departmentId: e.target.value })}>
                                                <option value="">-- Chọn Khoa --</option>
                                                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
                                            </select>
                                        </div>
                                        <div>
                                            <label style={{ fontWeight: 600, fontSize: '13px' }}>Học vị</label>
                                            <input className="sep-input" value={editFormData.degree} onChange={(e) => setEditFormData({ ...editFormData, degree: e.target.value })} />
                                        </div>
                                    </div>
                                )}
                                <button type="submit" className="sep-btn" style={{ marginTop: '8px', backgroundColor: '#d97706', color: 'white', padding: '12px' }}>
                                    Lưu Thay Đổi
                                </button>
                            </form>
                        </div>
                    </div>
                )}

                {/* MODAL RESET MẬT KHẨU */}
                {resetModalUser && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal" style={{ maxWidth: '420px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
                                <h3 style={{ margin: 0 }}>Đặt lại mật khẩu: {resetModalUser.username}</h3>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setResetModalUser(null)} />
                            </div>
                            <form onSubmit={handleResetPassword} style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Mật khẩu mới (tối thiểu 6 ký tự)</label>
                                    <input type="password" minLength={6} required className="sep-input" value={resetNewPass} onChange={(e) => setResetNewPass(e.target.value)} />
                                </div>
                                <button type="submit" className="sep-btn" style={{ backgroundColor: '#1a1d21', color: '#e5a823', padding: '11px' }}>
                                    Xác nhận đặt lại mật khẩu
                                </button>
                            </form>
                        </div>
                    </div>
                )}
            </div>
        </AdminLayout>
    );
}
