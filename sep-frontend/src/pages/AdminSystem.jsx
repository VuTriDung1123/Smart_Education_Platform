import { useEffect, useState } from 'react';
import { FaCodeBranch, FaCogs, FaDatabase, FaRobot, FaServer } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import adminSystemService from '../services/adminSystemService';

export default function AdminSystem() {
    const toast = useToast();
    const [aiLogs, setAiLogs] = useState([]);
    const [config, setConfig] = useState({
        aiSuggestion: true,
        plagiarismCheck: false,
        autoEmail: true,
        maintenanceMode: false
    });
    const [backingUp, setBackingUp] = useState(false);

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const [logs, cfgs] = await Promise.all([
                    adminSystemService.getAiLogs(),
                    adminSystemService.getConfigs()
                ]);
                if (active) {
                    setAiLogs(logs);
                    setConfig(cfgs);
                }
            } catch (err) {
                console.error('Lỗi tải cấu hình:', err);
            }
        })();
        return () => { active = false; };
    }, []);

    const toggleConfig = async (key) => {
        const nextVal = !config[key];
        setConfig((prev) => ({ ...prev, [key]: nextVal }));
        try {
            const updated = await adminSystemService.updateConfigs({ [key]: nextVal });
            setConfig(updated);
            toast.success('Đã lưu cấu hình vào cơ sở dữ liệu!');
        } catch (err) {
            setConfig((prev) => ({ ...prev, [key]: !nextVal }));
            toast.error(getErrorMessage(err, 'Không thể lưu cấu hình!'));
        }
    };

    const handleBackup = async () => {
        setBackingUp(true);
        try {
            await adminSystemService.downloadBackup();
            toast.success('Đã tải xuống bản sao lưu hệ thống (.json)!');
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi xuất bản sao lưu!'));
        } finally {
            setBackingUp(false);
        }
    };

    const acceptedCount = aiLogs.filter((l) => l.isAcceptedByStudent).length;
    const acceptRate = aiLogs.length > 0 ? Math.round((acceptedCount * 100) / aiLogs.length) : 0;

    return (
        <AdminLayout>
            <div className="fade-in">
                <h2 style={{ color: '#1a1d21', marginTop: 0, marginBottom: '22px', display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <FaCogs /> Core System &amp; AI Configuration
                </h2>

                <div className="sep-grid-2" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '24px', marginBottom: '24px' }}>
                    <div className="sep-card">
                        <h3 style={{ borderBottom: '2px solid #f1f5f9', paddingBottom: '10px', marginTop: 0, display: 'flex', alignItems: 'center', gap: '8px' }}>
                            <FaServer /> System Switches (Lưu PostgreSQL)
                        </h3>
                        <div style={{ display: 'flex', flexDirection: 'column', gap: '16px', marginTop: '16px' }}>
                            <ToggleRow label="Bật AI Gợi ý Môn học (AI Advisor)" isActive={config.aiSuggestion} onToggle={() => toggleConfig('aiSuggestion')} icon={<FaRobot color="#2563eb" />} />
                            <ToggleRow label="Kiểm tra Đạo văn (Plagiarism Check)" isActive={config.plagiarismCheck} onToggle={() => toggleConfig('plagiarismCheck')} icon={<FaCodeBranch color="#dc2626" />} />
                            <ToggleRow label="Tự động Gửi Thông báo (Auto-Notify)" isActive={config.autoEmail} onToggle={() => toggleConfig('autoEmail')} icon={<FaCogs color="#16a34a" />} />
                            <ToggleRow label="Chế độ Bảo trì Hệ thống" isActive={config.maintenanceMode} onToggle={() => toggleConfig('maintenanceMode')} icon={<FaServer color="#d97706" />} />
                        </div>
                    </div>

                    <div className="sep-card" style={{ display: 'flex', flexDirection: 'column', justifyContent: 'center', alignItems: 'center', textAlign: 'center' }}>
                        <FaDatabase size={54} color="#e5a823" style={{ marginBottom: '14px' }} />
                        <h3 style={{ margin: '0 0 10px 0' }}>Sao lưu Dữ liệu Học vụ (Snapshot Backup)</h3>
                        <p style={{ color: '#64748b', fontSize: '14px', marginBottom: '22px', maxWidth: '420px' }}>
                            Xuất tệp snapshot JSON chứa cấu hình hệ thống, danh mục Khoa, Học kỳ và thống kê học vụ an toàn (đã loại bỏ thông tin mật khẩu nhạy cảm).
                        </p>
                        <button
                            onClick={handleBackup}
                            disabled={backingUp}
                            className="sep-btn"
                            style={{ backgroundColor: '#1a1d21', color: '#e5a823', padding: '12px 28px', borderRadius: '30px', fontSize: '15px' }}
                        >
                            {backingUp ? 'Đang tạo bản sao lưu...' : '⬇️ Tải bản Backup Hệ thống (.json)'}
                        </button>
                    </div>
                </div>

                <div className="sep-card">
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '2px solid #f1f5f9', paddingBottom: '10px', marginBottom: '14px', flexWrap: 'wrap', gap: '8px' }}>
                        <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px' }}>
                            <FaRobot /> Nhật ký AI Recommendation Logs ({aiLogs.length})
                        </h3>
                        <span style={{ backgroundColor: '#dcfce7', color: '#166534', padding: '4px 12px', borderRadius: '16px', fontSize: '13px', fontWeight: 700 }}>
                            Tỷ lệ SV chấp nhận gợi ý: {acceptRate}% ({acceptedCount}/{aiLogs.length})
                        </span>
                    </div>
                    <div className="sep-table-wrap">
                        <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                            <thead>
                                <tr style={{ backgroundColor: '#f8fafc', borderBottom: '1px solid #e2e8f0' }}>
                                    <th style={{ padding: '12px' }}>Thời gian</th>
                                    <th style={{ padding: '12px' }}>Sinh viên</th>
                                    <th style={{ padding: '12px' }}>Loại gợi ý</th>
                                    <th style={{ padding: '12px' }}>Nội dung AI gợi ý</th>
                                    <th style={{ padding: '12px', textAlign: 'center' }}>Chấp nhận?</th>
                                </tr>
                            </thead>
                            <tbody>
                                {aiLogs.length === 0 ? (
                                    <tr><td colSpan="5" style={{ padding: '20px', textAlign: 'center', color: '#94a3b8' }}>AI chưa ghi nhận tương tác nào.</td></tr>
                                ) : aiLogs.map((log) => (
                                    <tr key={log.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                        <td style={{ padding: '12px', fontSize: '13px', whiteSpace: 'nowrap' }}>
                                            {log.generatedAt ? new Date(log.generatedAt).toLocaleString('vi-VN') : '—'}
                                        </td>
                                        <td style={{ padding: '12px', fontSize: '13px' }}>
                                            <strong>{log.studentName || 'N/A'}</strong>
                                            <div style={{ fontSize: '12px', color: '#64748b' }}>{log.studentCode}</div>
                                        </td>
                                        <td style={{ padding: '12px', fontWeight: 700, color: '#1d4ed8', fontSize: '13px' }}>{log.recommendationType}</td>
                                        <td style={{ padding: '12px', fontSize: '13px', color: '#475569' }}>{log.suggestedContent}</td>
                                        <td style={{ padding: '12px', textAlign: 'center' }}>
                                            <span style={{
                                                backgroundColor: log.isAcceptedByStudent ? '#dcfce7' : '#f1f5f9',
                                                color: log.isAcceptedByStudent ? '#166534' : '#64748b',
                                                padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700
                                            }}>
                                                {log.isAcceptedByStudent ? 'Đã đăng ký' : 'Chưa chọn'}
                                            </span>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </AdminLayout>
    );
}

const ToggleRow = ({ label, isActive, onToggle, icon }) => (
    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '12px 15px', backgroundColor: '#f8fafc', borderRadius: '8px', borderLeft: isActive ? '4px solid #16a34a' : '4px solid #cbd5e1' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '10px', fontWeight: 600, color: '#1e293b', fontSize: '14px' }}>
            {icon} {label}
        </div>
        <div
            onClick={onToggle}
            role="switch"
            aria-checked={isActive}
            style={{ width: '48px', height: '26px', backgroundColor: isActive ? '#16a34a' : '#cbd5e1', borderRadius: '15px', position: 'relative', cursor: 'pointer', transition: 'background-color 0.25s', flexShrink: 0 }}
        >
            <div style={{ width: '20px', height: '20px', backgroundColor: 'white', borderRadius: '50%', position: 'absolute', top: '3px', left: isActive ? '25px' : '3px', transition: 'left 0.25s', boxShadow: '0 2px 4px rgba(0,0,0,0.2)' }} />
        </div>
    </div>
);
