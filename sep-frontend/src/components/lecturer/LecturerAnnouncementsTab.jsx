import { useState } from 'react';
import { FaPaperPlane } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import lecturerService from '../../services/lecturerService';

export default function LecturerAnnouncementsTab({ selectedClass, announcements, onRefresh }) {
    const toast = useToast();
    const [newAnnouncement, setNewAnnouncement] = useState({ title: '', content: '' });
    const [sending, setSending] = useState(false);

    const handleSend = async (e) => {
        e.preventDefault();
        setSending(true);
        try {
            await lecturerService.createAnnouncement(selectedClass.classId, newAnnouncement);
            setNewAnnouncement({ title: '', content: '' });
            toast.success('Đã gửi thông báo đến toàn lớp!');
            onRefresh();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi gửi thông báo!'));
        } finally {
            setSending(false);
        }
    };

    return (
        <div className="sep-grid-2 fade-in" style={{ display: 'grid', gridTemplateColumns: '1fr 1.6fr', gap: '20px' }}>
            <div style={{ backgroundColor: '#f8fafc', padding: '18px', borderRadius: '10px', border: '1px solid #e2e8f0', height: 'fit-content' }}>
                <h4 style={{ marginTop: 0, marginBottom: '14px' }}>Gửi Thông Báo Lớp Học</h4>
                <form onSubmit={handleSend} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                    <input
                        className="sep-input"
                        placeholder="Tiêu đề thông báo *"
                        required
                        value={newAnnouncement.title}
                        onChange={(e) => setNewAnnouncement((prev) => ({ ...prev, title: e.target.value }))}
                    />
                    <textarea
                        rows="5"
                        className="sep-textarea"
                        placeholder="Nội dung thông báo gửi sinh viên *"
                        required
                        value={newAnnouncement.content}
                        onChange={(e) => setNewAnnouncement((prev) => ({ ...prev, content: e.target.value }))}
                    />
                    <button type="submit" disabled={sending} className="sep-btn" style={{ backgroundColor: '#1A237E', color: 'white', padding: '11px' }}>
                        <FaPaperPlane /> {sending ? 'Đang gửi...' : 'Gửi Thông Báo'}
                    </button>
                </form>
            </div>

            <div>
                {announcements.length === 0 ? (
                    <p style={{ textAlign: 'center', color: '#94a3b8', padding: '30px' }}>Chưa có thông báo nào trong lớp này.</p>
                ) : announcements.map((a) => (
                    <div key={a.id} style={{ backgroundColor: 'white', border: '1px solid #e2e8f0', padding: '16px', borderRadius: '10px', marginBottom: '12px', borderLeft: '4px solid #1A237E' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                            <h4 style={{ margin: 0, color: '#0f172a' }}>{a.title}</h4>
                            <span style={{ fontSize: '12px', color: '#64748b' }}>
                                {a.createdAt ? new Date(a.createdAt).toLocaleString('vi-VN') : ''}
                            </span>
                        </div>
                        <p style={{ margin: 0, color: '#334155', whiteSpace: 'pre-wrap', fontSize: '14px', lineHeight: 1.5 }}>{a.content}</p>
                    </div>
                ))}
            </div>
        </div>
    );
}
