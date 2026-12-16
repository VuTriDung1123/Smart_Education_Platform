import { useMemo, useState } from 'react';
import { FaBookOpen, FaCheckCircle, FaClock, FaSearch, FaSitemap } from 'react-icons/fa';

export default function StudentCurriculumTab({ curriculum }) {
    const [search, setSearch] = useState('');
    const [statusFilter, setStatusFilter] = useState('ALL');

    const safeGroups = useMemo(() => curriculum || [], [curriculum]);

    const electiveProgressEntries = useMemo(() => {
        const ep = safeGroups[0]?.electiveProgress;
        if (!ep || typeof ep !== 'object') return [];
        return Object.entries(ep);
    }, [safeGroups]);

    const stats = useMemo(() => {
        let totalSubjects = 0;
        let passedSubjects = 0;
        let studyingSubjects = 0;
        let passedCredits = 0;
        let totalCredits = 0;

        safeGroups.forEach((group) => {
            (group.subjects || []).forEach((s) => {
                totalSubjects += 1;
                totalCredits += Number(s.credits) || 0;
                if (s.status === 'PASSED') {
                    passedSubjects += 1;
                    passedCredits += Number(s.credits) || 0;
                } else if (s.status === 'STUDYING') {
                    studyingSubjects += 1;
                }
            });
        });

        return { totalSubjects, passedSubjects, studyingSubjects, passedCredits, totalCredits };
    }, [safeGroups]);

    const renderStatusBadge = (status) => {
        if (status === 'PASSED') {
            return (
                <span style={{ backgroundColor: '#dcfce7', color: '#15803d', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                    <FaCheckCircle /> Đã đạt
                </span>
            );
        }
        if (status === 'STUDYING') {
            return (
                <span style={{ backgroundColor: '#dbeafe', color: '#1d4ed8', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                    <FaClock /> Đang học
                </span>
            );
        }
        return (
            <span style={{ backgroundColor: '#f1f5f9', color: '#64748b', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 600 }}>
                Chưa học
            </span>
        );
    };

    const renderConstraints = (s) => {
        const items = [];
        if (s.previousCodes?.length > 0) {
            items.push(
                <span key="a" title="Môn học trước (a)" style={{ backgroundColor: '#fef3c7', color: '#92400e', padding: '2px 7px', borderRadius: '6px', fontSize: '11px', fontWeight: 700 }}>
                    a: {s.previousCodes.join(', ')}
                </span>
            );
        }
        if (s.prerequisiteCodes?.length > 0) {
            items.push(
                <span key="b" title="Môn tiên quyết (b)" style={{ backgroundColor: '#fee2e2', color: '#b91c1c', padding: '2px 7px', borderRadius: '6px', fontSize: '11px', fontWeight: 700 }}>
                    b: {s.prerequisiteCodes.join(', ')}
                </span>
            );
        }
        if (s.corequisiteCodes?.length > 0) {
            items.push(
                <span key="c" title="Môn song hành (c)" style={{ backgroundColor: '#e0e7ff', color: '#3730a3', padding: '2px 7px', borderRadius: '6px', fontSize: '11px', fontWeight: 700 }}>
                    c: {s.corequisiteCodes.join(', ')}
                </span>
            );
        }
        if (items.length === 0) return <span style={{ color: '#94a3b8', fontSize: '12px' }}>Không</span>;
        return <div style={{ display: 'flex', flexWrap: 'wrap', gap: '4px' }}>{items}</div>;
    };

    return (
        <div className="fade-in">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', flexWrap: 'wrap', gap: '12px' }}>
                <div>
                    <h2 style={{ color: '#006666', margin: 0, display: 'flex', alignItems: 'center', gap: '10px' }}>
                        <FaSitemap /> Chương trình khung đào tạo
                    </h2>
                    <p style={{ margin: '4px 0 0', fontSize: '13px', color: '#64748b' }}>
                        Ký hiệu điều kiện: <strong>a</strong> = Học trước • <strong>b</strong> = Tiên quyết (phải đạt ≥ 4.0) • <strong>c</strong> = Song hành
                    </p>
                </div>

                <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
                    <div style={{ position: 'relative' }}>
                        <FaSearch style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                        <input
                            className="sep-input"
                            placeholder="Tìm mã môn hoặc tên môn..."
                            value={search}
                            onChange={(e) => setSearch(e.target.value)}
                            style={{ paddingLeft: '34px', width: '240px', borderRadius: '20px' }}
                        />
                    </div>
                    <select
                        className="sep-select"
                        value={statusFilter}
                        onChange={(e) => setStatusFilter(e.target.value)}
                        style={{ width: '165px' }}
                    >
                        <option value="ALL">Tất cả trạng thái</option>
                        <option value="PASSED">Đã đạt</option>
                        <option value="STUDYING">Đang học</option>
                        <option value="NOT_STARTED">Chưa học</option>
                    </select>
                </div>
            </div>

            {/* OVERALL PROGRESS STRIP */}
            <div className="sep-grid-4" style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: '14px', marginBottom: '22px' }}>
                <div className="sep-card" style={{ borderLeft: '4px solid #006666' }}>
                    <div style={{ fontSize: '12px', color: '#64748b', fontWeight: 600 }}>Tổng số học phần</div>
                    <div style={{ fontSize: '26px', fontWeight: 800, color: '#0f172a', marginTop: '4px' }}>{stats.totalSubjects}</div>
                </div>
                <div className="sep-card" style={{ borderLeft: '4px solid #16a34a' }}>
                    <div style={{ fontSize: '12px', color: '#64748b', fontWeight: 600 }}>Học phần đã đạt</div>
                    <div style={{ fontSize: '26px', fontWeight: 800, color: '#16a34a', marginTop: '4px' }}>{stats.passedSubjects}</div>
                </div>
                <div className="sep-card" style={{ borderLeft: '4px solid #2563eb' }}>
                    <div style={{ fontSize: '12px', color: '#64748b', fontWeight: 600 }}>Đang theo học</div>
                    <div style={{ fontSize: '26px', fontWeight: 800, color: '#2563eb', marginTop: '4px' }}>{stats.studyingSubjects}</div>
                </div>
                <div className="sep-card" style={{ borderLeft: '4px solid #f59e0b' }}>
                    <div style={{ fontSize: '12px', color: '#64748b', fontWeight: 600 }}>Tín chỉ hoàn thành</div>
                    <div style={{ fontSize: '26px', fontWeight: 800, color: '#d97706', marginTop: '4px' }}>
                        {stats.passedCredits} <span style={{ fontSize: '14px', color: '#64748b' }}>/ {stats.totalCredits} TC</span>
                    </div>
                </div>
            </div>

            {/* ELECTIVE GROUP PROGRESS */}
            {electiveProgressEntries.length > 0 && (
                <div className="sep-card" style={{ marginBottom: '22px', backgroundColor: '#f8fafc' }}>
                    <h3 style={{ margin: '0 0 14px', color: '#0f766e', fontSize: '16px', display: 'flex', alignItems: 'center', gap: '8px' }}>
                        <FaBookOpen /> Tiến độ nhóm học phần Tự chọn
                    </h3>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: '12px' }}>
                        {electiveProgressEntries.map(([groupName, pair]) => {
                            const passed = Array.isArray(pair) ? Number(pair[0] || 0) : 0;
                            const required = Array.isArray(pair) ? Number(pair[1] || 0) : 0;
                            const pct = required > 0 ? Math.min(100, Math.round((passed * 100) / required)) : 100;
                            const satisfied = required > 0 && passed >= required;
                            return (
                                <div key={groupName} style={{ backgroundColor: 'white', border: '1px solid #e2e8f0', borderRadius: '10px', padding: '12px 14px' }}>
                                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                                        <span style={{ fontWeight: 700, fontSize: '13px', color: '#1e293b' }}>{groupName}</span>
                                        <span style={{ fontSize: '12px', fontWeight: 700, color: satisfied ? '#16a34a' : '#d97706' }}>
                                            {passed}/{required} TC {satisfied ? '✓ Đạt' : ''}
                                        </span>
                                    </div>
                                    <div style={{ height: '7px', backgroundColor: '#e2e8f0', borderRadius: '6px', overflow: 'hidden' }}>
                                        <div style={{ width: `${pct}%`, height: '100%', backgroundColor: satisfied ? '#16a34a' : '#f59e0b' }} />
                                    </div>
                                </div>
                            );
                        })}
                    </div>
                </div>
            )}

            {/* KNOWLEDGE BLOCK GROUPS */}
            {safeGroups.length === 0 ? (
                <div className="sep-card" style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>
                    Chưa có dữ liệu chương trình khung.
                </div>
            ) : (
                safeGroups.map((group) => {
                    const filteredSubjects = (group.subjects || []).filter((s) => {
                        const matchSearch =
                            (s.name || '').toLowerCase().includes(search.toLowerCase()) ||
                            (s.subjectCode || '').toLowerCase().includes(search.toLowerCase());
                        const matchStatus = statusFilter === 'ALL' || s.status === statusFilter;
                        return matchSearch && matchStatus;
                    });

                    if (filteredSubjects.length === 0 && (search || statusFilter !== 'ALL')) return null;

                    const groupPct = group.totalCount > 0 ? Math.round((group.passedCount * 100) / group.totalCount) : 0;

                    return (
                        <div key={group.category} className="sep-card" style={{ marginBottom: '20px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px', paddingBottom: '10px', borderBottom: '2px solid #e2e8f0', flexWrap: 'wrap', gap: '8px' }}>
                                <h3 style={{ margin: 0, color: '#006666', fontSize: '16px' }}>{group.semester || group.category}</h3>
                                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                                    <span style={{ fontSize: '13px', fontWeight: 700, color: '#0f766e' }}>
                                        Hoàn thành: {group.passedCount}/{group.totalCount} môn ({groupPct}%)
                                    </span>
                                </div>
                            </div>

                            <div className="sep-table-wrap">
                                <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                    <thead>
                                        <tr style={{ backgroundColor: '#f8fafc', borderBottom: '1px solid #cbd5e1', fontSize: '13px' }}>
                                            <th style={{ padding: '10px' }}>Mã môn</th>
                                            <th style={{ padding: '10px' }}>Tên học phần</th>
                                            <th style={{ padding: '10px', textAlign: 'center' }}>TC</th>
                                            <th style={{ padding: '10px' }}>Loại</th>
                                            <th style={{ padding: '10px' }}>Điều kiện (a/b/c)</th>
                                            <th style={{ padding: '10px', textAlign: 'center' }}>Điểm đạt</th>
                                            <th style={{ padding: '10px', textAlign: 'center' }}>Tiến độ</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {filteredSubjects.map((s) => (
                                            <tr key={s.id} style={{ borderBottom: '1px solid #f1f5f9', backgroundColor: s.status === 'PASSED' ? '#f0fdf4' : s.status === 'STUDYING' ? '#eff6ff' : 'white' }}>
                                                <td style={{ padding: '10px', fontWeight: 700, color: '#0f766e' }}>{s.subjectCode}</td>
                                                <td style={{ padding: '10px', fontWeight: 600, color: '#1e293b' }}>
                                                    {s.name}
                                                    {s.isCalculatedInGpa === false && (
                                                        <span style={{ marginLeft: '6px', backgroundColor: '#f1f5f9', color: '#475569', padding: '1px 6px', borderRadius: '8px', fontSize: '11px' }}>
                                                            Không tính GPA
                                                        </span>
                                                    )}
                                                </td>
                                                <td style={{ padding: '10px', textAlign: 'center', fontWeight: 700 }}>{s.credits}</td>
                                                <td style={{ padding: '10px', fontSize: '12px' }}>
                                                    {s.isElective ? (
                                                        <span style={{ backgroundColor: '#fef9c3', color: '#854d0e', padding: '2px 8px', borderRadius: '10px', fontWeight: 700 }}>
                                                            Tự chọn{s.electiveGroupName ? ` (${s.electiveGroupName})` : ''}
                                                        </span>
                                                    ) : (
                                                        <span style={{ backgroundColor: '#e0f2fe', color: '#0369a1', padding: '2px 8px', borderRadius: '10px', fontWeight: 700 }}>
                                                            Bắt buộc
                                                        </span>
                                                    )}
                                                </td>
                                                <td style={{ padding: '10px' }}>{renderConstraints(s)}</td>
                                                <td style={{ padding: '10px', textAlign: 'center', fontWeight: 700, color: '#0f172a' }}>
                                                    {s.score10 != null ? `${Number(s.score10).toFixed(1)} (${s.gradeLetter})` : '—'}
                                                </td>
                                                <td style={{ padding: '10px', textAlign: 'center' }}>{renderStatusBadge(s.status)}</td>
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
