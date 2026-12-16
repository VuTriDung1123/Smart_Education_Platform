import { useState } from 'react';
import { FaBook, FaCalendarDay, FaChevronLeft, FaChevronRight, FaClock, FaGraduationCap, FaMapMarkerAlt } from 'react-icons/fa';

const getMonday = (d) => {
    const date = new Date(d.getFullYear(), d.getMonth(), d.getDate());
    const day = date.getDay() || 7; // Sunday = 7
    date.setDate(date.getDate() - (day - 1));
    return date;
};

const formatDisplay = (date) => {
    const dd = String(date.getDate()).padStart(2, '0');
    const mm = String(date.getMonth() + 1).padStart(2, '0');
    return `${dd}/${mm}/${date.getFullYear()}`;
};

const formatInputDate = (date) => {
    const dd = String(date.getDate()).padStart(2, '0');
    const mm = String(date.getMonth() + 1).padStart(2, '0');
    return `${date.getFullYear()}-${mm}-${dd}`;
};

export default function StudentTimetableTab({ timetable, onOpenClassById }) {
    const [currentWeekDate, setCurrentWeekDate] = useState(new Date());

    const monday = getMonday(currentWeekDate);
    const dayLabels = ['Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7', 'Chủ nhật'];
    const days = dayLabels.map((label, i) => {
        const dt = new Date(monday);
        dt.setDate(monday.getDate() + i);
        return { d: i + 2, label, date: formatDisplay(dt) };
    });

    const unscheduled = timetable.filter((t) => !t.dayOfWeek || !t.session);

    const renderCell = (day, session) => {
        const matched = timetable.filter((t) => t.dayOfWeek === day && t.session === session);
        if (matched.length === 0) {
            return <td key={`${day}-${session}`} style={{ border: '1px solid #dee2e6', backgroundColor: 'white', padding: '5px', minHeight: '90px' }} />;
        }

        return (
            <td key={`${day}-${session}`} style={{ border: '1px solid #dee2e6', backgroundColor: 'white', padding: '5px', verticalAlign: 'top' }}>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
                    {matched.map((cls) => (
                        <div
                            key={cls.classId}
                            onClick={() => onOpenClassById(cls.classId)}
                            title="Bấm để vào Không gian lớp học LMS"
                            style={{
                                backgroundColor: '#eef2ff', borderRadius: '6px', padding: '9px',
                                display: 'flex', flexDirection: 'column', gap: '4px', textAlign: 'left',
                                borderLeft: '3px solid #006666', cursor: 'pointer', transition: 'transform 0.15s'
                            }}
                        >
                            <div style={{ color: '#1d4ed8', fontWeight: 700, fontSize: '12px', lineHeight: 1.35 }}>{cls.subject}</div>
                            <div style={{ color: '#334155', fontSize: '11px', fontWeight: 600 }}>{cls.classCode}</div>
                            <div style={{ color: '#475569', fontSize: '11px', display: 'flex', alignItems: 'center', gap: '4px' }}><FaBook size={10} color="#008080" /> Tiết: {cls.tiet}</div>
                            <div style={{ color: '#475569', fontSize: '11px', display: 'flex', alignItems: 'center', gap: '4px' }}><FaClock size={10} color="#008080" /> {cls.time}</div>
                            <div style={{ color: '#475569', fontSize: '11px', display: 'flex', alignItems: 'center', gap: '4px' }}><FaMapMarkerAlt size={10} color="#008080" /> P.{cls.room}</div>
                            <div style={{ color: '#0f766e', fontSize: '11px', fontWeight: 700, display: 'flex', alignItems: 'center', gap: '4px', marginTop: '2px' }}>
                                <FaGraduationCap size={11} /> Vào LMS →
                            </div>
                        </div>
                    ))}
                </div>
            </td>
        );
    };

    const shiftWeek = (deltaDays) => {
        setCurrentWeekDate((prev) => {
            const next = new Date(prev);
            next.setDate(prev.getDate() + deltaDays);
            return next;
        });
    };

    return (
        <div className="fade-in">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px', flexWrap: 'wrap', gap: '10px' }}>
                <input
                    type="date"
                    value={formatInputDate(currentWeekDate)}
                    onChange={(e) => e.target.value && setCurrentWeekDate(new Date(`${e.target.value}T00:00:00`))}
                    className="sep-input"
                    style={{ width: '180px', borderColor: '#008080', fontWeight: 700 }}
                />
                <div style={{ display: 'flex', gap: '8px' }}>
                    <button onClick={() => shiftWeek(-7)} className="sep-btn" style={{ backgroundColor: '#008080', color: 'white' }}><FaChevronLeft /></button>
                    <button onClick={() => setCurrentWeekDate(new Date())} className="sep-btn" style={{ backgroundColor: '#008080', color: 'white' }}><FaCalendarDay /> HIỆN TẠI</button>
                    <button onClick={() => shiftWeek(7)} className="sep-btn" style={{ backgroundColor: '#008080', color: 'white' }}><FaChevronRight /></button>
                </div>
            </div>

            <div className="sep-table-wrap" style={{ backgroundColor: 'white', borderRadius: '10px', boxShadow: '0 2px 8px rgba(0,0,0,0.05)' }}>
                <table style={{ width: '100%', minWidth: '960px', borderCollapse: 'collapse', textAlign: 'center' }}>
                    <thead>
                        <tr>
                            <th colSpan="2" style={{ backgroundColor: '#008080', color: 'white', padding: '14px', border: '1px solid #006666' }}>Ca học</th>
                            {days.map((day) => (
                                <th key={day.d} style={{ backgroundColor: '#008080', color: 'white', padding: '12px 6px', border: '1px solid #006666', width: '13%' }}>
                                    <div style={{ fontWeight: 700, fontSize: '14px' }}>{day.label}</div>
                                    <div style={{ fontSize: '11px', opacity: 0.9 }}>{day.date}</div>
                                </th>
                            ))}
                        </tr>
                    </thead>
                    <tbody>
                        {[1, 2, 3].map((ca, idx) => (
                            <tr key={ca}>
                                {idx === 0 && (
                                    <td rowSpan="3" style={{ backgroundColor: '#008080', color: 'white', fontWeight: 700, border: '1px solid #006666', width: '44px' }}>
                                        <div style={{ writingMode: 'vertical-rl', transform: 'rotate(180deg)', margin: 'auto' }}>Sáng</div>
                                    </td>
                                )}
                                <td style={{ backgroundColor: '#008080', color: 'white', fontWeight: 700, padding: '10px', border: '1px solid #006666', width: '58px' }}>Ca {ca}</td>
                                {days.map((d) => renderCell(d.d, ca))}
                            </tr>
                        ))}
                        {[4, 5, 6].map((ca, idx) => (
                            <tr key={ca}>
                                {idx === 0 && (
                                    <td rowSpan="3" style={{ backgroundColor: '#008080', color: 'white', fontWeight: 700, border: '1px solid #006666' }}>
                                        <div style={{ writingMode: 'vertical-rl', transform: 'rotate(180deg)', margin: 'auto' }}>Chiều / Tối</div>
                                    </td>
                                )}
                                <td style={{ backgroundColor: '#008080', color: 'white', fontWeight: 700, padding: '10px', border: '1px solid #006666' }}>Ca {ca}</td>
                                {days.map((d) => renderCell(d.d, ca))}
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>

            {unscheduled.length > 0 && (
                <div className="sep-card" style={{ marginTop: '18px' }}>
                    <h4 style={{ marginTop: 0, color: '#006666' }}>Các lớp đã đăng ký chưa xếp lịch cố định ({unscheduled.length})</h4>
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '10px' }}>
                        {unscheduled.map((u) => (
                            <button key={u.classId} onClick={() => onOpenClassById(u.classId)} className="sep-btn" style={{ backgroundColor: '#f1f5f9', color: '#0f172a', border: '1px solid #cbd5e1' }}>
                                {u.classCode} — {u.subject} (Vào LMS →)
                            </button>
                        ))}
                    </div>
                </div>
            )}
        </div>
    );
}
