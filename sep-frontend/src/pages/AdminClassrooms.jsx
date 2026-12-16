import { useCallback, useEffect, useState } from 'react';
import { FaChalkboard, FaLock, FaSearch, FaTimes, FaUnlock, FaUsers, FaUserTie } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import classroomService from '../services/classroomService';
import subjectService from '../services/subjectService';
import userService from '../services/userService';

const EMPTY_CLASS = {
    classCode: '', subjectId: '', lecturerId: '',
    semester: 'HK1', academicYear: '2025-2026', status: 'OPEN', maxCapacity: 40,
    dayOfWeek: '2', session: '1', tiet: '1 - 3', time: '06:45 - 09:15', room: ''
};

const SESSION_MAP = {
    '1': { tiet: '1 - 3', time: '06:45 - 09:15' },
    '2': { tiet: '4 - 6', time: '09:25 - 11:55' },
    '3': { tiet: '1 - 5', time: '06:45 - 11:00' },
    '4': { tiet: '7 - 9', time: '12:30 - 15:00' },
    '5': { tiet: '10 - 12', time: '15:10 - 17:40' },
    '6': { tiet: '13 - 15', time: '18:00 - 20:30' },
};

export default function AdminClassrooms() {
    const toast = useToast();
    const [classrooms, setClassrooms] = useState([]);
    const [subjects, setSubjects] = useState([]);
    const [lecturers, setLecturers] = useState([]);
    const [allStudents, setAllStudents] = useState([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState('');

    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editId, setEditId] = useState(null);
    const [formData, setFormData] = useState(EMPTY_CLASS);

    // Enrolled students modal
    const [rosterClass, setRosterClass] = useState(null);
    const [enrolledStudents, setEnrolledStudents] = useState([]);
    const [selectedStudentToAdd, setSelectedStudentToAdd] = useState('');

    const fetchData = useCallback(async () => {
        try {
            const [classData, subjectData, userData] = await Promise.all([
                classroomService.getAllClassrooms(),
                subjectService.getAllSubjects(),
                userService.getAllUsers()
            ]);
            setClassrooms(classData);
            setSubjects(subjectData);
            setLecturers(userData.filter((u) => (u.roles || []).some((r) => r.name === 'LECTURER')));
            setAllStudents(userData.filter((u) => (u.roles || []).some((r) => r.name === 'STUDENT')));
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải dữ liệu lớp học!'));
        } finally {
            setLoading(false);
        }
    }, [toast]);

    useEffect(() => {
        fetchData();
    }, [fetchData]);

    const openCreateModal = () => {
        setEditId(null);
        setFormData(EMPTY_CLASS);
        setIsModalOpen(true);
    };

    const openEditModal = (cls) => {
        setEditId(cls.id);
        setFormData({
            classCode: cls.classCode || '',
            subjectId: cls.subjectId || '',
            lecturerId: cls.lecturerId || '',
            semester: cls.semester || 'HK1',
            academicYear: cls.academicYear || '2025-2026',
            status: cls.status || 'OPEN',
            maxCapacity: cls.maxCapacity || 40,
            dayOfWeek: cls.dayOfWeek ? String(cls.dayOfWeek) : '',
            session: cls.session ? String(cls.session) : '',
            tiet: cls.tiet || '',
            time: cls.time || '',
            room: cls.room || ''
        });
        setIsModalOpen(true);
    };

    const handleSessionChange = (sessionVal) => {
        const defaults = SESSION_MAP[sessionVal] || { tiet: '', time: '' };
        setFormData((prev) => ({ ...prev, session: sessionVal, tiet: defaults.tiet, time: defaults.time }));
    };

    const handleSave = async (e) => {
        e.preventDefault();
        try {
            const payload = {
                classCode: formData.classCode.trim(),
                subjectId: formData.subjectId,
                lecturerId: formData.lecturerId || null,
                semester: formData.semester,
                academicYear: formData.academicYear,
                status: formData.status,
                maxCapacity: parseInt(formData.maxCapacity, 10) || 40,
                dayOfWeek: formData.dayOfWeek ? parseInt(formData.dayOfWeek, 10) : null,
                session: formData.session ? parseInt(formData.session, 10) : null,
                tiet: formData.tiet || null,
                time: formData.time || null,
                room: formData.room || null,
            };

            if (editId) {
                await classroomService.updateClassroom(editId, payload);
                toast.success('Đã cập nhật lớp học phần!');
            } else {
                await classroomService.createClassroom(payload);
                toast.success('Tạo lớp học phần thành công!');
            }
            setIsModalOpen(false);
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi lưu lớp học phần!'));
        }
    };

    const handleUnlock = async (cls) => {
        if (!window.confirm(`Mở khóa bảng điểm cho lớp ${cls.classCode}?`)) return;
        try {
            await classroomService.unlockGrades(cls.id);
            toast.success('Đã mở khóa bảng điểm!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi mở khóa!'));
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Bạn có chắc muốn xóa lớp học phần này?')) return;
        try {
            await classroomService.deleteClassroom(id);
            toast.success('Đã xóa lớp học phần!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa lớp học phần!'));
        }
    };

    const openRosterModal = async (cls) => {
        setRosterClass(cls);
        setSelectedStudentToAdd('');
        try {
            setEnrolledStudents(await classroomService.getEnrolledStudents(cls.id));
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải danh sách sinh viên!'));
        }
    };

    const handleAddStudent = async () => {
        if (!selectedStudentToAdd) return;
        try {
            await classroomService.addStudentToClass(rosterClass.id, selectedStudentToAdd);
            toast.success('Đã thêm sinh viên vào lớp!');
            setSelectedStudentToAdd('');
            setEnrolledStudents(await classroomService.getEnrolledStudents(rosterClass.id));
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể thêm sinh viên!'));
        }
    };

    const handleRemoveStudent = async (studentId) => {
        try {
            await classroomService.removeStudentFromClass(rosterClass.id, studentId);
            toast.success('Đã xóa sinh viên khỏi lớp!');
            setEnrolledStudents(await classroomService.getEnrolledStudents(rosterClass.id));
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa sinh viên!'));
        }
    };

    const filteredClassrooms = classrooms.filter((c) =>
        (c.classCode || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
        (c.subject || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
        (c.lecturer || '').toLowerCase().includes(searchTerm.toLowerCase())
    );

    const formatDay = (d) => (!d ? 'Chưa xếp' : d === 8 ? 'Chủ nhật' : `Thứ ${d}`);

    return (
        <AdminLayout>
            <div className="fade-in">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '22px', flexWrap: 'wrap', gap: '12px' }}>
                    <h2 style={{ color: '#0f172a', margin: 0 }}>Quản lý Lớp học phần &amp; Lịch giảng dạy</h2>
                    <div style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
                        <div style={{ position: 'relative' }}>
                            <FaSearch style={{ position: 'absolute', top: '50%', left: '12px', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                            <input
                                className="sep-input"
                                placeholder="Tìm mã lớp, tên môn, GV..."
                                value={searchTerm}
                                onChange={(e) => setSearchTerm(e.target.value)}
                                style={{ paddingLeft: '36px', width: '250px', borderRadius: '20px' }}
                            />
                        </div>
                        <button onClick={openCreateModal} className="sep-btn" style={{ backgroundColor: '#2563eb', color: 'white', borderRadius: '20px' }}>
                            + Tạo Lớp Mới
                        </button>
                    </div>
                </div>

                <div className="sep-card">
                    {loading ? <p>Đang tải dữ liệu...</p> : (
                        <div className="sep-table-wrap">
                            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#f8fafc', borderBottom: '2px solid #e2e8f0' }}>
                                        <th style={{ padding: '13px' }}>Mã Lớp / Kỳ</th>
                                        <th style={{ padding: '13px' }}>Môn học</th>
                                        <th style={{ padding: '13px' }}>Giảng viên</th>
                                        <th style={{ padding: '13px' }}>Lịch học &amp; Phòng</th>
                                        <th style={{ padding: '13px', textAlign: 'center' }}>Sĩ số</th>
                                        <th style={{ padding: '13px', textAlign: 'center' }}>Trạng thái</th>
                                        <th style={{ padding: '13px', textAlign: 'center' }}>Thao tác</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {filteredClassrooms.length > 0 ? filteredClassrooms.map((cls) => {
                                        const cap = cls.maxCapacity || 40;
                                        const isFull = cls.studentCount >= cap;
                                        return (
                                            <tr key={cls.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                                <td style={{ padding: '13px' }}>
                                                    <div style={{ fontWeight: 700, color: '#16a34a' }}>{cls.classCode}</div>
                                                    <div style={{ fontSize: '12px', color: '#64748b' }}>{cls.semester} {cls.academicYear}</div>
                                                </td>
                                                <td style={{ padding: '13px', fontWeight: 500 }}>
                                                    {cls.subject}
                                                    <div style={{ fontSize: '12px', color: '#64748b' }}>{cls.subjectCode} ({cls.credits} TC)</div>
                                                </td>
                                                <td style={{ padding: '13px' }}>
                                                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', color: cls.lecturer === 'Chưa phân công' ? '#dc2626' : '#1e293b', fontWeight: 600 }}>
                                                        <FaUserTie color="#1d4ed8" /> {cls.lecturer}
                                                    </span>
                                                </td>
                                                <td style={{ padding: '13px', fontSize: '13px', color: '#475569' }}>
                                                    <div><strong>{formatDay(cls.dayOfWeek)}</strong> {cls.session ? `• Ca ${cls.session}` : ''}</div>
                                                    <div style={{ fontSize: '12px', color: '#64748b' }}>
                                                        {cls.tiet ? `Tiết ${cls.tiet}` : 'Chưa xếp tiết'}{cls.room ? ` • P.${cls.room}` : ''}
                                                    </div>
                                                </td>
                                                <td style={{ padding: '13px', textAlign: 'center' }}>
                                                    <button
                                                        onClick={() => openRosterModal(cls)}
                                                        title="Quản lý danh sách sinh viên"
                                                        style={{
                                                            backgroundColor: isFull ? '#fee2e2' : '#e0f2fe',
                                                            color: isFull ? '#991b1b' : '#075985',
                                                            border: 'none', padding: '5px 11px', borderRadius: '16px',
                                                            fontSize: '12px', fontWeight: 700, cursor: 'pointer', display: 'inline-flex', alignItems: 'center', gap: '5px'
                                                        }}
                                                    >
                                                        <FaUsers /> {cls.studentCount} / {cap}
                                                    </button>
                                                </td>
                                                <td style={{ padding: '13px', textAlign: 'center' }}>
                                                    <span style={{
                                                        backgroundColor: cls.status === 'OPEN' ? '#dcfce7' : '#e2e8f0',
                                                        color: cls.status === 'OPEN' ? '#166534' : '#475569',
                                                        padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700
                                                    }}>
                                                        {cls.status}
                                                    </span>
                                                    {cls.isLocked && (
                                                        <div style={{ marginTop: '4px', fontSize: '11px', color: '#dc2626', fontWeight: 700 }}>
                                                            <FaLock /> Đã khóa điểm
                                                        </div>
                                                    )}
                                                </td>
                                                <td style={{ padding: '13px', textAlign: 'center', whiteSpace: 'nowrap' }}>
                                                    <button onClick={() => openEditModal(cls)} style={{ background: 'transparent', border: '1px solid #2563eb', color: '#2563eb', padding: '4px 9px', borderRadius: '4px', cursor: 'pointer', marginRight: '5px', fontSize: '12px' }}>Sửa</button>
                                                    {cls.isLocked && (
                                                        <button onClick={() => handleUnlock(cls)} title="Mở khóa bảng điểm" style={{ background: 'transparent', border: '1px solid #d97706', color: '#d97706', padding: '4px 8px', borderRadius: '4px', cursor: 'pointer', marginRight: '5px', fontSize: '12px' }}><FaUnlock /></button>
                                                    )}
                                                    <button onClick={() => handleDelete(cls.id)} style={{ background: 'transparent', border: '1px solid #dc2626', color: '#dc2626', padding: '4px 9px', borderRadius: '4px', cursor: 'pointer', fontSize: '12px' }}>Xóa</button>
                                                </td>
                                            </tr>
                                        );
                                    }) : (
                                        <tr><td colSpan="7" style={{ padding: '24px', textAlign: 'center', color: '#94a3b8' }}>Chưa có lớp học phần nào.</td></tr>
                                    )}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>

                {/* MODAL TẠO / SỬA LỚP HỌC PHẦN */}
                {isModalOpen && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal" style={{ maxWidth: '620px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '18px' }}>
                                <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <FaChalkboard /> {editId ? 'Chỉnh Sửa Lớp Học Phần' : 'Tạo Lớp Học Phần Mới'}
                                </h3>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setIsModalOpen(false)} />
                            </div>
                            <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Mã Lớp Học (VD: IT01-WEB) *</label>
                                        <input className="sep-input" value={formData.classCode} onChange={(e) => setFormData({ ...formData, classCode: e.target.value })} required />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Trạng thái &amp; Sĩ số tối đa</label>
                                        <div style={{ display: 'flex', gap: '8px' }}>
                                            <select className="sep-select" value={formData.status} onChange={(e) => setFormData({ ...formData, status: e.target.value })}>
                                                <option value="OPEN">OPEN</option>
                                                <option value="CLOSED">CLOSED</option>
                                            </select>
                                            <input type="number" min="1" max="300" className="sep-input" style={{ width: '90px' }} value={formData.maxCapacity} onChange={(e) => setFormData({ ...formData, maxCapacity: e.target.value })} />
                                        </div>
                                    </div>
                                </div>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Chọn Học Phần *</label>
                                    <select className="sep-select" value={formData.subjectId} onChange={(e) => setFormData({ ...formData, subjectId: e.target.value })} required>
                                        <option value="">-- Chọn học phần --</option>
                                        {subjects.map((sub) => <option key={sub.id} value={sub.id}>[{sub.subjectCode}] {sub.name} ({sub.credits} TC)</option>)}
                                    </select>
                                </div>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Phân công Giảng viên</label>
                                    <select className="sep-select" value={formData.lecturerId} onChange={(e) => setFormData({ ...formData, lecturerId: e.target.value })}>
                                        <option value="">-- Chưa phân công --</option>
                                        {lecturers.map((lec) => <option key={lec.id} value={lec.id}>{lec.fullName} ({lec.username})</option>)}
                                    </select>
                                </div>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: '12px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Học kỳ</label>
                                        <input className="sep-input" value={formData.semester} onChange={(e) => setFormData({ ...formData, semester: e.target.value })} placeholder="HK1" />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Năm học</label>
                                        <input className="sep-input" value={formData.academicYear} onChange={(e) => setFormData({ ...formData, academicYear: e.target.value })} placeholder="2025-2026" />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Phòng học</label>
                                        <input className="sep-input" value={formData.room} onChange={(e) => setFormData({ ...formData, room: e.target.value })} placeholder="VD: B204" />
                                    </div>
                                </div>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr 1fr', gap: '10px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Thứ</label>
                                        <select className="sep-select" value={formData.dayOfWeek} onChange={(e) => setFormData({ ...formData, dayOfWeek: e.target.value })}>
                                            <option value="">Chưa xếp</option>
                                            <option value="2">Thứ 2</option>
                                            <option value="3">Thứ 3</option>
                                            <option value="4">Thứ 4</option>
                                            <option value="5">Thứ 5</option>
                                            <option value="6">Thứ 6</option>
                                            <option value="7">Thứ 7</option>
                                            <option value="8">Chủ nhật</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Ca học</label>
                                        <select className="sep-select" value={formData.session} onChange={(e) => handleSessionChange(e.target.value)}>
                                            <option value="">Chưa xếp</option>
                                            <option value="1">Ca 1 (Sáng)</option>
                                            <option value="2">Ca 2 (Sáng)</option>
                                            <option value="3">Ca 3 (Sáng)</option>
                                            <option value="4">Ca 4 (Chiều)</option>
                                            <option value="5">Ca 5 (Chiều)</option>
                                            <option value="6">Ca 6 (Tối)</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Tiết</label>
                                        <input className="sep-input" value={formData.tiet} onChange={(e) => setFormData({ ...formData, tiet: e.target.value })} placeholder="1 - 3" />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Giờ học</label>
                                        <input className="sep-input" value={formData.time} onChange={(e) => setFormData({ ...formData, time: e.target.value })} placeholder="06:45 - 09:15" />
                                    </div>
                                </div>
                                <button type="submit" className="sep-btn" style={{ marginTop: '8px', backgroundColor: '#2563eb', color: 'white', padding: '12px' }}>
                                    {editId ? 'Cập Nhật Lớp Học' : 'Tạo Lớp Học Phần'}
                                </button>
                            </form>
                        </div>
                    </div>
                )}

                {/* MODAL QUẢN LÝ SINH VIÊN TRONG LỚP (ENROLLMENTS) */}
                {rosterClass && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal" style={{ maxWidth: '640px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
                                <h3 style={{ margin: 0 }}>Danh sách SV lớp {rosterClass.classCode} ({enrolledStudents.length}/{rosterClass.maxCapacity || 40})</h3>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setRosterClass(null)} />
                            </div>
                            <div style={{ display: 'flex', gap: '10px', marginBottom: '16px' }}>
                                <select className="sep-select" value={selectedStudentToAdd} onChange={(e) => setSelectedStudentToAdd(e.target.value)}>
                                    <option value="">-- Chọn sinh viên để thêm vào lớp --</option>
                                    {allStudents.map((st) => (
                                        <option key={st.id} value={st.id}>{st.studentCode || st.username} - {st.fullName}</option>
                                    ))}
                                </select>
                                <button className="sep-btn" onClick={handleAddStudent} style={{ backgroundColor: '#16a34a', color: 'white', whiteSpace: 'nowrap' }}>
                                    + Thêm SV
                                </button>
                            </div>
                            <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '14px' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#f8fafc', borderBottom: '1px solid #e2e8f0' }}>
                                        <th style={{ padding: '10px', textAlign: 'left' }}>MSSV</th>
                                        <th style={{ padding: '10px', textAlign: 'left' }}>Họ và Tên</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Thao tác</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {enrolledStudents.length === 0 ? (
                                        <tr><td colSpan="3" style={{ padding: '18px', textAlign: 'center', color: '#94a3b8' }}>Chưa có sinh viên nào đăng ký lớp này.</td></tr>
                                    ) : enrolledStudents.map((st) => (
                                        <tr key={st.studentId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                            <td style={{ padding: '10px', fontWeight: 700 }}>{st.studentCode}</td>
                                            <td style={{ padding: '10px' }}>{st.fullName}</td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>
                                                <button onClick={() => handleRemoveStudent(st.studentId)} style={{ background: 'none', border: '1px solid #dc2626', color: '#dc2626', padding: '3px 8px', borderRadius: '4px', cursor: 'pointer', fontSize: '12px' }}>Xóa khỏi lớp</button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </div>
                )}
            </div>
        </AdminLayout>
    );
}
