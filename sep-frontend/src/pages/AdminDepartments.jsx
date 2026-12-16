import { useCallback, useEffect, useState } from 'react';
import { FaBuilding, FaCheck, FaEdit, FaTimes, FaTrash } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import adminAcademicService from '../services/adminAcademicService';

export default function AdminDepartments() {
    const toast = useToast();
    const [departments, setDepartments] = useState([]);
    const [name, setName] = useState('');
    const [editId, setEditId] = useState(null);
    const [editName, setEditName] = useState('');

    const fetchData = useCallback(async () => {
        try {
            setDepartments(await adminAcademicService.getDepartments());
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể tải danh sách Khoa!'));
        }
    }, [toast]);

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const data = await adminAcademicService.getDepartments();
                if (active) setDepartments(data);
            } catch (err) {
                if (active) toast.error(getErrorMessage(err, 'Không thể tải danh sách Khoa!'));
            }
        })();
        return () => { active = false; };
    }, [toast]);

    const handleCreate = async (e) => {
        e.preventDefault();
        try {
            await adminAcademicService.createDepartment(name.trim());
            setName('');
            toast.success('Thêm Khoa mới thành công!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi thêm Khoa!'));
        }
    };

    const handleUpdate = async (id) => {
        try {
            await adminAcademicService.updateDepartment(id, editName.trim());
            setEditId(null);
            toast.success('Đã cập nhật tên Khoa!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi cập nhật Khoa!'));
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Bạn có chắc chắn muốn xóa Khoa này?')) return;
        try {
            await adminAcademicService.deleteDepartment(id);
            toast.success('Đã xóa Khoa thành công!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa Khoa!'));
        }
    };

    return (
        <AdminLayout>
            <div className="fade-in">
                <h2 style={{ color: '#1a1d21', marginTop: 0, marginBottom: '22px', display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <FaBuilding /> Quản lý Khoa / Viện (Departments)
                </h2>

                <div className="sep-grid-2" style={{ display: 'grid', gridTemplateColumns: '1fr 2fr', gap: '24px' }}>
                    <div className="sep-card" style={{ height: 'fit-content' }}>
                        <h4 style={{ marginTop: 0 }}>Thêm Khoa Mới</h4>
                        <form onSubmit={handleCreate} style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
                            <input
                                type="text"
                                className="sep-input"
                                placeholder="Tên Khoa (VD: Khoa Công nghệ Thông tin)..."
                                value={name}
                                onChange={(e) => setName(e.target.value)}
                                required
                            />
                            <button type="submit" className="sep-btn" style={{ backgroundColor: '#e5a823', color: '#1a1d21', padding: '11px' }}>
                                + Lưu Khoa
                            </button>
                        </form>
                    </div>

                    <div className="sep-card">
                        <div className="sep-table-wrap">
                            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#1a1d21', color: 'white' }}>
                                        <th style={{ padding: '13px' }}>STT</th>
                                        <th style={{ padding: '13px' }}>Tên Khoa</th>
                                        <th style={{ padding: '13px', textAlign: 'center' }}>Số Giảng viên</th>
                                        <th style={{ padding: '13px', textAlign: 'center' }}>Thao tác</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {departments.length === 0 ? (
                                        <tr><td colSpan="4" style={{ padding: '20px', textAlign: 'center', color: '#94a3b8' }}>Chưa có Khoa nào.</td></tr>
                                    ) : departments.map((d, index) => (
                                        <tr key={d.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                            <td style={{ padding: '13px' }}>{index + 1}</td>
                                            <td style={{ padding: '13px', fontWeight: 700, color: '#1d4ed8' }}>
                                                {editId === d.id ? (
                                                    <input className="sep-input" value={editName} onChange={(e) => setEditName(e.target.value)} />
                                                ) : d.name}
                                            </td>
                                            <td style={{ padding: '13px', textAlign: 'center' }}>
                                                <span style={{ backgroundColor: '#e2e8f0', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>
                                                    {d.lecturerCount ?? 0} GV
                                                </span>
                                            </td>
                                            <td style={{ padding: '13px', textAlign: 'center', whiteSpace: 'nowrap' }}>
                                                {editId === d.id ? (
                                                    <>
                                                        <button onClick={() => handleUpdate(d.id)} style={{ background: 'none', border: 'none', color: '#16a34a', cursor: 'pointer', marginRight: '8px' }}><FaCheck size={16} /></button>
                                                        <button onClick={() => setEditId(null)} style={{ background: 'none', border: 'none', color: '#64748b', cursor: 'pointer' }}><FaTimes size={16} /></button>
                                                    </>
                                                ) : (
                                                    <>
                                                        <button onClick={() => { setEditId(d.id); setEditName(d.name); }} style={{ background: 'none', border: 'none', color: '#2563eb', cursor: 'pointer', marginRight: '10px' }}><FaEdit size={16} /></button>
                                                        <button onClick={() => handleDelete(d.id)} style={{ background: 'none', border: 'none', color: '#dc2626', cursor: 'pointer' }}><FaTrash size={16} /></button>
                                                    </>
                                                )}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </div>
        </AdminLayout>
    );
}
