import { useRef, useState } from 'react';
import { FaCamera, FaCheckCircle, FaLock, FaSave, FaTimes, FaUserEdit } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useAuth } from '../../context/authContext';
import { useToast } from '../../context/toastContext';
import authService from '../../services/authService';
import studentService from '../../services/studentService';

export default function StudentProfileTab({ profile, onProfileUpdated }) {
    const toast = useToast();
    const { refreshUser } = useAuth();
    const avatarInputRef = useRef(null);

    const [editing, setEditing] = useState(false);
    const [form, setForm] = useState(null);
    const [saving, setSaving] = useState(false);

    const [showPassModal, setShowPassModal] = useState(false);
    const [passForm, setPassForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });

    if (!profile) {
        return <div className="sep-card" style={{ textAlign: 'center', color: '#64748b' }}>Đang tải hồ sơ sinh viên...</div>;
    }

    const startEditing = () => {
        setForm({
            fullName: profile.fullName || '',
            studentCode: profile.studentCode || '',
            gender: profile.gender || 'Nam',
            dateOfBirth: profile.dateOfBirth || '',
            placeOfBirth: profile.placeOfBirth || '',
            major: profile.major || '',
            batch: profile.batch || '',
            phone: profile.phone || ''
        });
        setEditing(true);
    };

    const handleSaveProfile = async (e) => {
        e.preventDefault();
        setSaving(true);
        try {
            await studentService.updateProfile(form);
            await refreshUser();
            toast.success('Đã cập nhật hồ sơ cá nhân thành công!');
            setEditing(false);
            onProfileUpdated();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi cập nhật hồ sơ!'));
        } finally {
            setSaving(false);
        }
    };

    const handleAvatarChange = async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        try {
            await studentService.uploadAvatar(file);
            await refreshUser();
            toast.success('Đã cập nhật ảnh đại diện!');
            onProfileUpdated();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải ảnh đại diện!'));
        } finally {
            e.target.value = '';
        }
    };

    const handleChangePassword = async (e) => {
        e.preventDefault();
        if (passForm.newPassword !== passForm.confirmPassword) {
            toast.warning('Mật khẩu xác nhận không khớp!');
            return;
        }
        try {
            await authService.changePassword(passForm.currentPassword, passForm.newPassword);
            toast.success('Đổi mật khẩu thành công!');
            setShowPassModal(false);
            setPassForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể đổi mật khẩu!'));
        }
    };

    const handleRegisterFaceVector = async () => {
        // Generate a deterministic normalized 16-D demo face embedding bound to this student's identity
        // (Can be replaced directly by face-api.js descriptor output on production camera stream)
        const seedStr = `${profile.id || profile.username}_SEP_FACE_V1`;
        const vec = [];
        let norm = 0;
        for (let i = 0; i < 16; i++) {
            const code = seedStr.charCodeAt(i % seedStr.length);
            const val = Math.sin((code + 1) * (i + 3.14159));
            vec.push(val);
            norm += val * val;
        }
        const mag = Math.sqrt(norm) || 1;
        const normalized = vec.map((v) => Number((v / mag).toFixed(6)));
        try {
            const res = await studentService.registerFace(normalized);
            localStorage.setItem('sep_demo_face_vector', JSON.stringify(normalized));
            toast.success(res.message || 'Đã đăng ký vector khuôn mặt thành công!');
            onProfileUpdated();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi đăng ký dữ liệu khuôn mặt!'));
        }
    };

    const displayName = profile.fullName || profile.username || 'Sinh viên';

    return (
        <div className="fade-in sep-grid-2" style={{ display: 'grid', gridTemplateColumns: '1fr 2fr', gap: '24px' }}>
            <div className="sep-card" style={{ textAlign: 'center', height: 'fit-content' }}>
                {profile.avatarUrl ? (
                    <img src={profile.avatarUrl} alt="Avatar" style={{ width: '115px', height: '115px', borderRadius: '50%', objectFit: 'cover', border: '4px solid #006666', marginBottom: '14px' }} />
                ) : (
                    <div style={{ width: '115px', height: '115px', borderRadius: '50%', backgroundColor: '#006666', color: 'white', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '44px', fontWeight: 700, margin: '0 auto 14px' }}>
                        {displayName.charAt(0).toUpperCase()}
                    </div>
                )}
                <h2 style={{ margin: '0 0 4px 0', color: '#0f172a', fontSize: '20px' }}>{displayName}</h2>
                <p style={{ color: '#006666', fontWeight: 700, margin: '0 0 10px 0', fontSize: '14px' }}>{profile.major}</p>
                <span style={{ backgroundColor: '#dcfce7', color: '#166534', padding: '5px 14px', borderRadius: '20px', fontSize: '12px', fontWeight: 700 }}>
                    Trạng thái: {profile.status}
                </span>

                <div style={{ marginTop: '24px', display: 'flex', flexDirection: 'column', gap: '10px' }}>
                    <input type="file" accept="image/*" ref={avatarInputRef} style={{ display: 'none' }} onChange={handleAvatarChange} />
                    <button onClick={() => avatarInputRef.current?.click()} className="sep-btn" style={{ backgroundColor: '#f1f5f9', color: '#0f172a', border: '1px solid #cbd5e1' }}>
                        <FaUserEdit /> Cập nhật Avatar
                    </button>
                    <button onClick={() => setShowPassModal(true)} className="sep-btn" style={{ backgroundColor: '#f1f5f9', color: '#0f172a', border: '1px solid #cbd5e1' }}>
                        <FaLock /> Đổi mật khẩu
                    </button>
                    <button onClick={handleRegisterFaceVector} className="sep-btn" style={{ backgroundColor: profile.hasFaceVector ? '#dcfce7' : '#ede9fe', color: profile.hasFaceVector ? '#166534' : '#5b21b6' }}>
                        {profile.hasFaceVector ? <><FaCheckCircle /> Cập nhật Khuôn mặt AI</> : <><FaCamera /> Đăng ký Khuôn mặt AI</>}
                    </button>
                </div>
            </div>

            <div className="sep-card">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '2px solid #f1f5f9', paddingBottom: '12px', marginBottom: '20px' }}>
                    <h3 style={{ margin: 0, color: '#006666' }}>Thông tin Hồ sơ Sinh viên</h3>
                    {!editing && (
                        <button onClick={startEditing} className="sep-btn" style={{ backgroundColor: '#006666', color: 'white', padding: '7px 14px', fontSize: '13px' }}>
                            <FaUserEdit /> Chỉnh sửa hồ sơ
                        </button>
                    )}
                </div>

                {!editing ? (
                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '18px' }}>
                        <InfoField label="Họ và Tên" value={profile.fullName} />
                        <InfoField label="Mã Sinh Viên (MSSV)" value={profile.studentCode} />
                        <InfoField label="Tên đăng nhập" value={profile.username} />
                        <InfoField label="Email trường" value={profile.email} />
                        <InfoField label="Giới tính" value={profile.gender || 'Chưa cập nhật'} />
                        <InfoField label="Ngày sinh" value={profile.dateOfBirth || 'Chưa cập nhật'} />
                        <InfoField label="Nơi sinh" value={profile.placeOfBirth || 'Chưa cập nhật'} />
                        <InfoField label="Số điện thoại" value={profile.phone || 'Chưa cập nhật'} />
                        <InfoField label="Chuyên ngành" value={profile.major} />
                        <InfoField label="Khóa học" value={profile.batch} />
                    </div>
                ) : (
                    <form onSubmit={handleSaveProfile} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Họ và Tên *</label>
                                <input className="sep-input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Mã Sinh Viên (MSSV) *</label>
                                <input className="sep-input" required value={form.studentCode} onChange={(e) => setForm({ ...form, studentCode: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Giới tính</label>
                                <select className="sep-select" value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })}>
                                    <option value="Nam">Nam</option>
                                    <option value="Nữ">Nữ</option>
                                    <option value="Khác">Khác</option>
                                </select>
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Ngày sinh</label>
                                <input className="sep-input" placeholder="DD/MM/YYYY" value={form.dateOfBirth} onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Nơi sinh</label>
                                <input className="sep-input" value={form.placeOfBirth} onChange={(e) => setForm({ ...form, placeOfBirth: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Số điện thoại</label>
                                <input className="sep-input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Chuyên ngành</label>
                                <input className="sep-input" value={form.major} onChange={(e) => setForm({ ...form, major: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Khóa học (VD: 2023)</label>
                                <input className="sep-input" value={form.batch} onChange={(e) => setForm({ ...form, batch: e.target.value })} />
                            </div>
                        </div>
                        <div style={{ display: 'flex', gap: '10px', marginTop: '8px' }}>
                            <button type="submit" disabled={saving} className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white' }}>
                                <FaSave /> {saving ? 'Đang lưu...' : 'Lưu Hồ Sơ'}
                            </button>
                            <button type="button" onClick={() => setEditing(false)} className="sep-btn" style={{ backgroundColor: '#e2e8f0', color: '#334155' }}>
                                Hủy
                            </button>
                        </div>
                    </form>
                )}
            </div>

            {showPassModal && (
                <div className="sep-modal-backdrop">
                    <div className="sep-modal" style={{ maxWidth: '420px' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
                            <h3 style={{ margin: 0 }}>Đổi Mật Khẩu</h3>
                            <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setShowPassModal(false)} />
                        </div>
                        <form onSubmit={handleChangePassword} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                            <input type="password" required className="sep-input" placeholder="Mật khẩu hiện tại *" value={passForm.currentPassword} onChange={(e) => setPassForm({ ...passForm, currentPassword: e.target.value })} />
                            <input type="password" required minLength={6} className="sep-input" placeholder="Mật khẩu mới (tối thiểu 6 ký tự) *" value={passForm.newPassword} onChange={(e) => setPassForm({ ...passForm, newPassword: e.target.value })} />
                            <input type="password" required minLength={6} className="sep-input" placeholder="Nhập lại mật khẩu mới *" value={passForm.confirmPassword} onChange={(e) => setPassForm({ ...passForm, confirmPassword: e.target.value })} />
                            <button type="submit" className="sep-btn" style={{ backgroundColor: '#006666', color: 'white', padding: '11px' }}>
                                Xác nhận đổi mật khẩu
                            </button>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}

const InfoField = ({ label, value }) => (
    <div>
        <div style={{ color: '#64748b', fontSize: '12px', marginBottom: '3px' }}>{label}</div>
        <div style={{ fontWeight: 700, fontSize: '15px', color: '#0f172a' }}>{value || '—'}</div>
    </div>
);
