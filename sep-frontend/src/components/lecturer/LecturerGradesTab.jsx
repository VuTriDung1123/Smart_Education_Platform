import { useRef, useState } from 'react';
import { FaFileExcel, FaFileExport, FaLock, FaSave } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import lecturerService from '../../services/lecturerService';

export default function LecturerGradesTab({
    selectedClass,
    students,
    editGrades,
    setEditGrades,
    isGradesLocked,
    onGradesUpdated,
    onLocked
}) {
    const toast = useToast();
    const fileInputRef = useRef(null);
    const [saving, setSaving] = useState(false);

    const handleGradeChange = (studentId, type, value) => {
        if (isGradesLocked) return;
        setEditGrades((prev) => ({ ...prev, [`${studentId}_${type}`]: value }));
    };

    const handleSaveGrades = async () => {
        if (isGradesLocked) {
            toast.warning('Bảng điểm đã bị khóa!');
            return;
        }
        const items = [];
        for (const s of students) {
            const rawP = editGrades[`${s.studentId}_process`];
            const rawF = editGrades[`${s.studentId}_final`];
            const p = rawP !== '' && rawP !== undefined ? parseFloat(rawP) : null;
            const f = rawF !== '' && rawF !== undefined ? parseFloat(rawF) : null;
            if ((p !== null && (Number.isNaN(p) || p < 0 || p > 10)) || (f !== null && (Number.isNaN(f) || f < 0 || f > 10))) {
                toast.error(`Điểm của ${s.fullName} (${s.studentCode}) phải nằm trong khoảng 0 - 10!`);
                return;
            }
            if (p !== null || f !== null) {
                items.push({ studentId: s.studentId, processScore: p, finalScore: f });
            }
        }
        if (items.length === 0) {
            toast.info('Chưa có điểm mới để lưu.');
            return;
        }

        setSaving(true);
        try {
            const res = await lecturerService.saveBulkGrades(selectedClass.classId, items);
            toast.success(res.message || 'Đã lưu bảng điểm thành công!');
            onGradesUpdated();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi khi lưu bảng điểm!'));
        } finally {
            setSaving(false);
        }
    };

    const handleLockGrades = async () => {
        if (!window.confirm('Khóa bảng điểm sẽ tự động chốt điểm tổng kết, cập nhật GPA và Transcript cho tất cả sinh viên trong lớp và không thể tự sửa lại. Tiếp tục?')) {
            return;
        }
        try {
            const res = await lecturerService.lockGrades(selectedClass.classId);
            toast.success(res.message || 'Đã khóa bảng điểm & đồng bộ kết quả học tập!');
            onLocked();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi khóa bảng điểm!'));
        }
    };

    const handleExportExcel = async () => {
        try {
            await lecturerService.exportGradesExcel(selectedClass.classId, selectedClass.classCode);
            toast.success('Đã xuất file Excel mẫu danh sách sinh viên!');
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi xuất file Excel!'));
        }
    };

    const handleImportExcel = async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        try {
            const res = await lecturerService.importGradesExcel(selectedClass.classId, file);
            toast.success(res.message || 'Import điểm thành công!');
            onGradesUpdated();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi import điểm từ Excel!'));
        } finally {
            e.target.value = '';
        }
    };

    return (
        <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '16px', flexWrap: 'wrap', gap: '10px' }}>
                <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
                    <button onClick={handleExportExcel} className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white' }}>
                        <FaFileExport /> Xuất Excel Mẫu
                    </button>
                    <input type="file" accept=".xlsx" style={{ display: 'none' }} ref={fileInputRef} onChange={handleImportExcel} />
                    {!isGradesLocked && (
                        <button onClick={() => fileInputRef.current?.click()} className="sep-btn" style={{ backgroundColor: '#0284c7', color: 'white' }}>
                            <FaFileExcel /> Import Điểm Excel
                        </button>
                    )}
                </div>
                <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
                    {!isGradesLocked && (
                        <button onClick={handleSaveGrades} disabled={saving} className="sep-btn" style={{ backgroundColor: '#FF6D00', color: 'white' }}>
                            <FaSave /> {saving ? 'Đang lưu...' : 'Lưu Nháp'}
                        </button>
                    )}
                    <button
                        onClick={handleLockGrades}
                        disabled={isGradesLocked}
                        className="sep-btn"
                        style={{ backgroundColor: isGradesLocked ? '#64748b' : '#dc2626', color: 'white' }}
                    >
                        <FaLock /> {isGradesLocked ? 'Bảng điểm đã khóa' : 'Khóa & Chốt Bảng Điểm'}
                    </button>
                </div>
            </div>

            <div className="sep-table-wrap">
                <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'center' }}>
                    <thead>
                        <tr style={{ backgroundColor: '#1A237E', color: 'white' }}>
                            <th style={{ padding: '12px' }}>STT</th>
                            <th style={{ padding: '12px', textAlign: 'left' }}>MSSV</th>
                            <th style={{ padding: '12px', textAlign: 'left' }}>Họ và Tên</th>
                            <th style={{ padding: '12px', width: '140px' }}>Quá trình (40%)</th>
                            <th style={{ padding: '12px', width: '140px' }}>Thi cuối kỳ (60%)</th>
                            <th style={{ padding: '12px' }}>Tổng kết</th>
                            <th style={{ padding: '12px' }}>Điểm chữ</th>
                        </tr>
                    </thead>
                    <tbody>
                        {students.length === 0 ? (
                            <tr><td colSpan="7" style={{ padding: '22px', color: '#94a3b8' }}>Chưa có sinh viên nào đăng ký lớp học phần này.</td></tr>
                        ) : students.map((s, index) => {
                            const rawP = editGrades[`${s.studentId}_process`];
                            const rawF = editGrades[`${s.studentId}_final`];
                            const p = parseFloat(rawP);
                            const f = parseFloat(rawF);
                            const hasBoth = !Number.isNaN(p) && !Number.isNaN(f);
                            const totalNum = hasBoth ? Math.round((p * 0.4 + f * 0.6) * 10) / 10 : null;
                            const letter = totalNum === null ? '—' : toLetter(totalNum);

                            return (
                                <tr key={s.studentId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                    <td style={{ padding: '11px' }}>{index + 1}</td>
                                    <td style={{ padding: '11px', textAlign: 'left', fontWeight: 700 }}>{s.studentCode}</td>
                                    <td style={{ padding: '11px', textAlign: 'left' }}>{s.fullName}</td>
                                    <td style={{ padding: '11px' }}>
                                        <input
                                            type="number" min="0" max="10" step="0.1"
                                            value={rawP ?? ''}
                                            onChange={(e) => handleGradeChange(s.studentId, 'process', e.target.value)}
                                            disabled={isGradesLocked}
                                            className="sep-input"
                                            style={{ width: '95px', textAlign: 'center', padding: '7px', backgroundColor: isGradesLocked ? '#f1f5f9' : 'white' }}
                                        />
                                    </td>
                                    <td style={{ padding: '11px' }}>
                                        <input
                                            type="number" min="0" max="10" step="0.1"
                                            value={rawF ?? ''}
                                            onChange={(e) => handleGradeChange(s.studentId, 'final', e.target.value)}
                                            disabled={isGradesLocked}
                                            className="sep-input"
                                            style={{ width: '95px', textAlign: 'center', padding: '7px', backgroundColor: isGradesLocked ? '#f1f5f9' : 'white' }}
                                        />
                                    </td>
                                    <td style={{ padding: '11px', fontWeight: 700, color: totalNum === null ? '#94a3b8' : (totalNum >= 4.0 ? '#16a34a' : '#dc2626') }}>
                                        {totalNum === null ? '—' : totalNum.toFixed(1)}
                                    </td>
                                    <td style={{ padding: '11px', fontWeight: 700, color: totalNum === null ? '#94a3b8' : (totalNum >= 4.0 ? '#1d4ed8' : '#dc2626') }}>
                                        {letter}
                                    </td>
                                </tr>
                            );
                        })}
                    </tbody>
                </table>
            </div>
        </div>
    );
}

const toLetter = (s) => {
    if (s >= 8.5) return 'A';
    if (s >= 8.0) return 'B+';
    if (s >= 7.0) return 'B';
    if (s >= 6.5) return 'C+';
    if (s >= 5.5) return 'C';
    if (s >= 5.0) return 'D+';
    if (s >= 4.0) return 'D';
    return 'F';
};
