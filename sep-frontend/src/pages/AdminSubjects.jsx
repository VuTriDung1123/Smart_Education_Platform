import React, { useCallback, useEffect, useState } from 'react';
import { FaBook, FaSearch, FaTimes } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import subjectService from '../services/subjectService';

const EMPTY_SUBJECT = {
    subjectCode: '',
    name: '',
    credits: 3,
    isElective: 'false',
    isCalculatedInGpa: 'true',
    category: 'Chuyên ngành',
    electiveGroupName: '',
    requiredElectiveCredits: '',
    description: '',
    previousSubjectIds: [],
    prerequisiteSubjectIds: [],
    corequisiteSubjectIds: []
};

export default function AdminSubjects() {
    const toast = useToast();
    const [subjects, setSubjects] = useState([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState('');

    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editId, setEditId] = useState(null);
    const [formData, setFormData] = useState(EMPTY_SUBJECT);

    const fetchSubjects = useCallback(async () => {
        try {
            const data = await subjectService.getAllSubjects();
            setSubjects(data);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải danh sách học phần!'));
        } finally {
            setLoading(false);
        }
    }, [toast]);

    useEffect(() => {
        fetchSubjects();
    }, [fetchSubjects]);

    const openCreateModal = () => {
        setEditId(null);
        setFormData(EMPTY_SUBJECT);
        setIsModalOpen(true);
    };

    const openEditModal = (subject) => {
        setEditId(subject.id);
        setFormData({
            subjectCode: subject.subjectCode || '',
            name: subject.name || '',
            credits: subject.credits ?? 3,
            isElective: String(Boolean(subject.isElective)),
            isCalculatedInGpa: String(subject.isCalculatedInGpa !== false),
            category: subject.category || 'Chuyên ngành',
            electiveGroupName: subject.electiveGroupName || '',
            requiredElectiveCredits: subject.requiredElectiveCredits ?? '',
            description: subject.description || '',
            previousSubjectIds: (subject.previousSubjects || []).map((s) => s.id),
            prerequisiteSubjectIds: (subject.prerequisiteSubjects || []).map((s) => s.id),
            corequisiteSubjectIds: (subject.corequisiteSubjects || []).map((s) => s.id),
        });
        setIsModalOpen(true);
    };

    const toggleRelationId = (field, id) => {
        setFormData((prev) => {
            const list = prev[field] || [];
            const exists = list.includes(id);
            return { ...prev, [field]: exists ? list.filter((x) => x !== id) : [...list, id] };
        });
    };

    const handleSave = async (e) => {
        e.preventDefault();
        try {
            const payload = {
                subjectCode: formData.subjectCode.trim(),
                name: formData.name.trim(),
                credits: parseInt(formData.credits, 10),
                isElective: formData.isElective === 'true',
                isCalculatedInGpa: formData.isCalculatedInGpa === 'true',
                category: formData.category,
                electiveGroupName: formData.isElective === 'true' ? (formData.electiveGroupName || null) : null,
                requiredElectiveCredits: formData.isElective === 'true' && formData.requiredElectiveCredits !== ''
                    ? parseInt(formData.requiredElectiveCredits, 10) : null,
                description: formData.description || null,
                previousSubjectIds: formData.previousSubjectIds,
                prerequisiteSubjectIds: formData.prerequisiteSubjectIds,
                corequisiteSubjectIds: formData.corequisiteSubjectIds,
            };

            if (editId) {
                await subjectService.updateSubject(editId, payload);
                toast.success('Đã cập nhật học phần!');
            } else {
                await subjectService.createSubject(payload);
                toast.success('Đã thêm học phần mới!');
            }
            setIsModalOpen(false);
            fetchSubjects();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi lưu học phần!'));
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Bạn có chắc muốn xóa học phần này?')) return;
        try {
            await subjectService.deleteSubject(id);
            toast.success('Đã xóa học phần!');
            fetchSubjects();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa học phần!'));
        }
    };

    const filteredSubjects = subjects.filter((sub) =>
        (sub.name || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
        (sub.subjectCode || '').toLowerCase().includes(searchTerm.toLowerCase())
    );

    const groupedSubjects = filteredSubjects.reduce((groups, subject) => {
        const groupName = subject.category || 'Chưa phân loại';
        if (!groups[groupName]) groups[groupName] = [];
        groups[groupName].push(subject);
        return groups;
    }, {});

    const selectableSubjects = subjects.filter((s) => s.id !== editId);

    return (
        <AdminLayout>
            <div className="fade-in">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '22px', flexWrap: 'wrap', gap: '12px' }}>
                    <h2 style={{ color: '#0f172a', margin: 0 }}>Quản lý Chương trình Đào tạo &amp; Điều kiện Học phần</h2>
                    <div style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
                        <div style={{ position: 'relative' }}>
                            <FaSearch style={{ position: 'absolute', top: '50%', left: '12px', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                            <input
                                type="text"
                                className="sep-input"
                                placeholder="Tìm mã hoặc tên môn..."
                                value={searchTerm}
                                onChange={(e) => setSearchTerm(e.target.value)}
                                style={{ paddingLeft: '36px', width: '250px', borderRadius: '20px' }}
                            />
                        </div>
                        <button onClick={openCreateModal} className="sep-btn" style={{ backgroundColor: '#2563eb', color: 'white', borderRadius: '20px' }}>
                            + Thêm Môn học
                        </button>
                    </div>
                </div>

                <div className="sep-card" style={{ padding: 0, overflow: 'hidden' }}>
                    {loading ? <p style={{ padding: '20px' }}>Đang tải dữ liệu...</p> : (
                        <div className="sep-table-wrap">
                            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#1a1d21', color: 'white' }}>
                                        <th style={{ padding: '14px' }}>Mã HP</th>
                                        <th style={{ padding: '14px' }}>Tên môn học</th>
                                        <th style={{ padding: '14px', textAlign: 'center' }}>TC</th>
                                        <th style={{ padding: '14px', textAlign: 'center' }}>Tính GPA</th>
                                        <th style={{ padding: '14px' }}>Điều kiện (a / b / c)</th>
                                        <th style={{ padding: '14px', textAlign: 'center' }}>Loại môn</th>
                                        <th style={{ padding: '14px', textAlign: 'center' }}>Thao tác</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {Object.keys(groupedSubjects).length > 0 ? Object.keys(groupedSubjects).map((category) => (
                                        <React.Fragment key={category}>
                                            <tr style={{ backgroundColor: '#f1f5f9', borderBottom: '2px solid #cbd5e1' }}>
                                                <td colSpan="7" style={{ padding: '10px 14px', fontWeight: 700, color: '#334155', fontSize: '14px' }}>
                                                    📁 Khối kiến thức: <span style={{ color: '#1d4ed8' }}>{category}</span> ({groupedSubjects[category].length} môn)
                                                </td>
                                            </tr>
                                            {groupedSubjects[category].map((sub) => (
                                                <tr key={sub.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                                    <td style={{ padding: '13px', fontWeight: 700, color: '#1d4ed8' }}>{sub.subjectCode}</td>
                                                    <td style={{ padding: '13px', fontWeight: 500 }}>
                                                        {sub.name}
                                                        {sub.electiveGroupName && (
                                                            <div style={{ fontSize: '12px', color: '#dc2626', marginTop: '3px', fontStyle: 'italic' }}>
                                                                {sub.electiveGroupName}{sub.requiredElectiveCredits ? ` (${sub.requiredElectiveCredits} TC)` : ''}
                                                            </div>
                                                        )}
                                                    </td>
                                                    <td style={{ padding: '13px', textAlign: 'center', fontWeight: 600 }}>{sub.credits}</td>
                                                    <td style={{ padding: '13px', textAlign: 'center' }}>
                                                        {sub.isCalculatedInGpa !== false
                                                            ? <span style={{ color: '#16a34a', fontWeight: 700 }}>Có</span>
                                                            : <span style={{ color: '#94a3b8' }}>Không</span>}
                                                    </td>
                                                    <td style={{ padding: '10px 13px' }}>
                                                        <ConditionBadge label="Học trước (a)" list={sub.previousSubjects} />
                                                        <ConditionBadge label="Tiên quyết (b)" list={sub.prerequisiteSubjects} color="#fee2e2" textColor="#991b1b" />
                                                        <ConditionBadge label="Song hành (c)" list={sub.corequisiteSubjects} color="#e0f2fe" textColor="#075985" />
                                                        {(!sub.previousSubjects?.length && !sub.prerequisiteSubjects?.length && !sub.corequisiteSubjects?.length) && (
                                                            <span style={{ color: '#94a3b8', fontSize: '12px', fontStyle: 'italic' }}>Không có</span>
                                                        )}
                                                    </td>
                                                    <td style={{ padding: '13px', textAlign: 'center' }}>
                                                        <span style={{
                                                            backgroundColor: sub.isElective ? '#fef3c7' : '#dbeafe',
                                                            color: sub.isElective ? '#92400e' : '#1e40af',
                                                            padding: '4px 9px', borderRadius: '12px', fontSize: '12px', fontWeight: 700, whiteSpace: 'nowrap'
                                                        }}>
                                                            {sub.isElective ? 'Tự chọn' : 'Bắt buộc'}
                                                        </span>
                                                    </td>
                                                    <td style={{ padding: '13px', textAlign: 'center', whiteSpace: 'nowrap' }}>
                                                        <button onClick={() => openEditModal(sub)} style={{ background: 'transparent', border: '1px solid #2563eb', color: '#2563eb', padding: '4px 10px', borderRadius: '4px', cursor: 'pointer', marginRight: '6px', fontSize: '12px' }}>Sửa</button>
                                                        <button onClick={() => handleDelete(sub.id)} style={{ background: 'transparent', border: '1px solid #dc2626', color: '#dc2626', padding: '4px 10px', borderRadius: '4px', cursor: 'pointer', fontSize: '12px' }}>Xóa</button>
                                                    </td>
                                                </tr>
                                            ))}
                                        </React.Fragment>
                                    )) : (
                                        <tr><td colSpan="7" style={{ padding: '24px', textAlign: 'center', color: '#94a3b8' }}>Không tìm thấy môn học nào.</td></tr>
                                    )}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>

                {isModalOpen && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal" style={{ maxWidth: '680px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '18px' }}>
                                <h3 style={{ margin: 0, color: '#0f172a', display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <FaBook /> {editId ? 'Cập Nhật Học Phần' : 'Thêm Học Phần Mới'}
                                </h3>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setIsModalOpen(false)} />
                            </div>
                            <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Mã học phần *</label>
                                        <input className="sep-input" value={formData.subjectCode} onChange={(e) => setFormData({ ...formData, subjectCode: e.target.value })} required />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Khối kiến thức</label>
                                        <select className="sep-select" value={formData.category} onChange={(e) => setFormData({ ...formData, category: e.target.value })}>
                                            <option value="Cơ bản">Cơ bản</option>
                                            <option value="Chính trị">Chính trị</option>
                                            <option value="Chuyên ngành">Chuyên ngành</option>
                                            <option value="Thể chất & QP-AN">Thể chất &amp; QP-AN</option>
                                        </select>
                                    </div>
                                </div>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Tên môn học *</label>
                                    <input className="sep-input" value={formData.name} onChange={(e) => setFormData({ ...formData, name: e.target.value })} required />
                                </div>
                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: '12px' }}>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Số tín chỉ *</label>
                                        <input type="number" min="1" max="15" className="sep-input" value={formData.credits} onChange={(e) => setFormData({ ...formData, credits: e.target.value })} required />
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Loại môn</label>
                                        <select className="sep-select" value={formData.isElective} onChange={(e) => setFormData({ ...formData, isElective: e.target.value })}>
                                            <option value="false">Bắt buộc</option>
                                            <option value="true">Tự chọn</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label style={{ fontWeight: 600, fontSize: '13px' }}>Tính vào GPA?</label>
                                        <select className="sep-select" value={formData.isCalculatedInGpa} onChange={(e) => setFormData({ ...formData, isCalculatedInGpa: e.target.value })}>
                                            <option value="true">Có tính GPA</option>
                                            <option value="false">Không tính GPA</option>
                                        </select>
                                    </div>
                                </div>

                                {formData.isElective === 'true' && (
                                    <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr', gap: '12px' }}>
                                        <div>
                                            <label style={{ fontWeight: 600, fontSize: '13px' }}>Tên nhóm tự chọn</label>
                                            <input className="sep-input" value={formData.electiveGroupName} onChange={(e) => setFormData({ ...formData, electiveGroupName: e.target.value })} placeholder="VD: Tự chọn (Cần 12 TC)" />
                                        </div>
                                        <div>
                                            <label style={{ fontWeight: 600, fontSize: '13px' }}>Số TC yêu cầu nhóm</label>
                                            <input type="number" min="0" className="sep-input" value={formData.requiredElectiveCredits} onChange={(e) => setFormData({ ...formData, requiredElectiveCredits: e.target.value })} />
                                        </div>
                                    </div>
                                )}

                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Mô tả học phần</label>
                                    <textarea rows="2" className="sep-textarea" value={formData.description} onChange={(e) => setFormData({ ...formData, description: e.target.value })} />
                                </div>

                                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: '10px', marginTop: '4px' }}>
                                    <RelationPicker
                                        title="Môn học trước (a)"
                                        subjects={selectableSubjects}
                                        selected={formData.previousSubjectIds}
                                        onToggle={(id) => toggleRelationId('previousSubjectIds', id)}
                                    />
                                    <RelationPicker
                                        title="Môn tiên quyết (b)"
                                        subjects={selectableSubjects}
                                        selected={formData.prerequisiteSubjectIds}
                                        onToggle={(id) => toggleRelationId('prerequisiteSubjectIds', id)}
                                    />
                                    <RelationPicker
                                        title="Môn song hành (c)"
                                        subjects={selectableSubjects}
                                        selected={formData.corequisiteSubjectIds}
                                        onToggle={(id) => toggleRelationId('corequisiteSubjectIds', id)}
                                    />
                                </div>

                                <button type="submit" className="sep-btn" style={{ marginTop: '8px', backgroundColor: '#16a34a', color: 'white', padding: '12px' }}>
                                    Lưu Học Phần
                                </button>
                            </form>
                        </div>
                    </div>
                )}
            </div>
        </AdminLayout>
    );
}

const ConditionBadge = ({ label, list, color = '#f1f5f9', textColor = '#334155' }) => {
    if (!list || list.length === 0) return null;
    return (
        <div style={{ marginBottom: '4px', display: 'flex', alignItems: 'center', flexWrap: 'wrap', gap: '4px' }}>
            <span style={{ fontSize: '11px', color: '#64748b', minWidth: '82px' }}>{label}:</span>
            {list.map((p) => (
                <span key={p.id} title={p.name} style={{ backgroundColor: color, color: textColor, padding: '2px 6px', borderRadius: '4px', fontSize: '11px', fontWeight: 700, cursor: 'help' }}>
                    {p.subjectCode}
                </span>
            ))}
        </div>
    );
};

const RelationPicker = ({ title, subjects, selected, onToggle }) => (
    <div style={{ border: '1px solid #e2e8f0', borderRadius: '8px', padding: '8px', backgroundColor: '#f8fafc' }}>
        <div style={{ fontSize: '12px', fontWeight: 700, marginBottom: '6px', color: '#334155' }}>
            {title} ({selected.length})
        </div>
        <div style={{ maxHeight: '130px', overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: '4px' }}>
            {subjects.map((s) => (
                <label key={s.id} style={{ fontSize: '11px', display: 'flex', alignItems: 'center', gap: '5px', cursor: 'pointer' }}>
                    <input type="checkbox" checked={selected.includes(s.id)} onChange={() => onToggle(s.id)} />
                    <span>{s.subjectCode} - {s.name}</span>
                </label>
            ))}
        </div>
    </div>
);
