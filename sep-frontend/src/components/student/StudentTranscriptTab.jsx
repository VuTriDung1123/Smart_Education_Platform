import { useMemo, useState } from 'react';
import { FaAward, FaCheckCircle, FaFileAlt, FaPrint, FaTimesCircle } from 'react-icons/fa';

export default function StudentTranscriptTab({ transcriptData }) {
    const [semesterFilter, setSemesterFilter] = useState('ALL');

    const info = transcriptData?.thong_tin_sinh_vien || {};
    const details = useMemo(
        () => transcriptData?.bang_diem_chi_tiet || [],
        [transcriptData]
    );
    const summary = transcriptData?.tong_ket || {};

    const semesters = useMemo(() => {
        const set = new Set();
        details.forEach((d) => set.add(d.hoc_ky || 'Chưa xác định'));
        return Array.from(set);
    }, [details]);

    const grouped = useMemo(() => {
        const map = new Map();
        details.forEach((item) => {
            const sem = item.hoc_ky || 'Chưa xác định';
            if (semesterFilter !== 'ALL' && sem !== semesterFilter) return;
            if (!map.has(sem)) map.set(sem, []);
            map.get(sem).push(item);
        });
        return Array.from(map.entries());
    }, [details, semesterFilter]);

    if (!transcriptData) {
        return <div className="sep-card" style={{ textAlign: 'center', color: '#64748b' }}>Đang tải bảng điểm tổng hợp...</div>;
    }

    return (
        <div className="fade-in">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', flexWrap: 'wrap', gap: '12px' }}>
                <div>
                    <h2 style={{ color: '#006666', margin: 0, display: 'flex', alignItems: 'center', gap: '10px' }}>
                        <FaFileAlt /> Bảng điểm Tổng hợp (Transcript)
                    </h2>
                    <div style={{ fontSize: '13px', color: '#64748b', marginTop: '4px' }}>
                        Sinh viên: <strong>{info.ho_ten || '—'}</strong> • MSSV: <strong>{info.ma_sinh_vien || '—'}</strong> • Ngành: <strong>{info.chuyen_nganh || '—'}</strong>
                    </div>
                </div>
                <div className="no-print" style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
                    {semesters.length > 1 && (
                        <select
                            className="sep-select"
                            value={semesterFilter}
                            onChange={(e) => setSemesterFilter(e.target.value)}
                            style={{ width: '210px' }}
                        >
                            <option value="ALL">Tất cả học kỳ ({semesters.length})</option>
                            {semesters.map((sem) => (
                                <option key={sem} value={sem}>{sem}</option>
                            ))}
                        </select>
                    )}
                    <button
                        onClick={() => window.print()}
                        className="sep-btn"
                        style={{ backgroundColor: '#006666', color: 'white' }}
                    >
                        <FaPrint /> In bảng điểm
                    </button>
                </div>
            </div>

            {/* SUMMARY KPI CARDS */}
            <div className="sep-grid-4" style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: '16px', marginBottom: '24px' }}>
                <div className="sep-card" style={{ borderTop: '4px solid #006666', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>GPA Tích lũy (Hệ 4)</div>
                    <div style={{ fontSize: '32px', fontWeight: 800, color: '#006666', marginTop: '6px' }}>
                        {Number(summary.gpa_he_4 || 0).toFixed(2)}
                    </div>
                </div>
                <div className="sep-card" style={{ borderTop: '4px solid #0284c7', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>GPA Tích lũy (Hệ 10)</div>
                    <div style={{ fontSize: '32px', fontWeight: 800, color: '#0284c7', marginTop: '6px' }}>
                        {Number(summary.gpa_he_10 || 0).toFixed(2)}
                    </div>
                </div>
                <div className="sep-card" style={{ borderTop: '4px solid #f59e0b', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>Tín chỉ đã tích lũy</div>
                    <div style={{ fontSize: '32px', fontWeight: 800, color: '#d97706', marginTop: '6px' }}>
                        {summary.tong_tin_chi_tich_luy ?? 0}
                    </div>
                    <div style={{ fontSize: '12px', color: '#64748b' }}>
                        ({summary.tin_chi_tinh_gpa ?? 0} TC tính GPA)
                    </div>
                </div>
                <div className="sep-card" style={{ borderTop: '4px solid #16a34a', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>Xếp loại học lực</div>
                    <div style={{ fontSize: '22px', fontWeight: 800, color: '#16a34a', marginTop: '12px', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '6px' }}>
                        <FaAward /> {summary.xep_loai || 'Chưa xếp loại'}
                    </div>
                </div>
            </div>

            {grouped.length === 0 ? (
                <div className="sep-card" style={{ textAlign: 'center', padding: '44px 20px', color: '#64748b' }}>
                    Chưa có điểm tổng kết chính thức. Khi Giảng viên chốt và khóa bảng điểm của lớp học phần, kết quả sẽ tự động đồng bộ vào bảng điểm này.
                </div>
            ) : (
                grouped.map(([semesterName, items]) => {
                    const semPassedCredits = items.filter((i) => i.dat).reduce((acc, i) => acc + (Number(i.tin_chi) || 0), 0);
                    return (
                        <div key={semesterName} className="sep-card" style={{ marginBottom: '20px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '14px', paddingBottom: '10px', borderBottom: '2px solid #e2e8f0', flexWrap: 'wrap', gap: '8px' }}>
                                <h3 style={{ margin: 0, color: '#0f766e', fontSize: '17px' }}>📅 {semesterName}</h3>
                                <span style={{ fontSize: '13px', fontWeight: 700, color: '#475569' }}>
                                    {items.length} học phần • Đạt {semPassedCredits} tín chỉ
                                </span>
                            </div>

                            <div className="sep-table-wrap">
                                <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                    <thead>
                                        <tr style={{ backgroundColor: '#f8fafc', borderBottom: '1px solid #cbd5e1', fontSize: '13px' }}>
                                            <th style={{ padding: '11px' }}>Mã môn</th>
                                            <th style={{ padding: '11px' }}>Tên học phần</th>
                                            <th style={{ padding: '11px', textAlign: 'center' }}>Số TC</th>
                                            <th style={{ padding: '11px', textAlign: 'center' }}>Điểm hệ 10</th>
                                            <th style={{ padding: '11px', textAlign: 'center' }}>Điểm hệ 4</th>
                                            <th style={{ padding: '11px', textAlign: 'center' }}>Điểm chữ</th>
                                            <th style={{ padding: '11px', textAlign: 'center' }}>Kết quả</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {items.map((g, idx) => (
                                            <tr key={`${semesterName}-${g.ma_mon}-${idx}`} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                                <td style={{ padding: '11px', fontWeight: 700, color: '#0f766e' }}>{g.ma_mon}</td>
                                                <td style={{ padding: '11px', fontWeight: 600, color: '#1e293b' }}>
                                                    {g.ten_mon}
                                                    {g.tinh_gpa === false && (
                                                        <span style={{ marginLeft: '8px', backgroundColor: '#f1f5f9', color: '#475569', padding: '2px 7px', borderRadius: '10px', fontSize: '11px', fontWeight: 600 }}>
                                                            Không tính GPA
                                                        </span>
                                                    )}
                                                </td>
                                                <td style={{ padding: '11px', textAlign: 'center', fontWeight: 700 }}>{g.tin_chi}</td>
                                                <td style={{ padding: '11px', textAlign: 'center', fontWeight: 700, color: g.dat ? '#0f172a' : '#dc2626' }}>
                                                    {Number(g.diem_he_10).toFixed(1)}
                                                </td>
                                                <td style={{ padding: '11px', textAlign: 'center', fontWeight: 700 }}>
                                                    {Number(g.diem_he_4).toFixed(1)}
                                                </td>
                                                <td style={{ padding: '11px', textAlign: 'center' }}>
                                                    <span style={{
                                                        backgroundColor: g.dat ? '#dcfce7' : '#fee2e2',
                                                        color: g.dat ? '#15803d' : '#b91c1c',
                                                        padding: '4px 10px', borderRadius: '8px', fontWeight: 800, fontSize: '13px'
                                                    }}>
                                                        {g.diem_chu}
                                                    </span>
                                                </td>
                                                <td style={{ padding: '11px', textAlign: 'center' }}>
                                                    {g.dat ? (
                                                        <span style={{ color: '#16a34a', fontWeight: 700, fontSize: '13px', display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                                                            <FaCheckCircle /> Đạt
                                                        </span>
                                                    ) : (
                                                        <span style={{ color: '#dc2626', fontWeight: 700, fontSize: '13px', display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                                                            <FaTimesCircle /> Học lại
                                                        </span>
                                                    )}
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    );
                })
            )}
        </div>
    );
}
