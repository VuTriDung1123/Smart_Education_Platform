import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { FaEye, FaEyeSlash, FaGraduationCap, FaLock, FaUser } from 'react-icons/fa';
import { useAuth } from '../context/authContext';
import { getErrorMessage } from '../api/axiosClient';

export default function Login() {
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [showPass, setShowPass] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState('');
    const navigate = useNavigate();
    const { user, login } = useAuth();

    if (user?.token && user?.role) {
        if (user.role === 'ADMIN') return <Navigate to="/admin" replace />;
        if (user.role === 'LECTURER') return <Navigate to="/lecturer" replace />;
        if (user.role === 'STUDENT') return <Navigate to="/student" replace />;
    }

    const handleLogin = async (e) => {
        e.preventDefault();
        setError('');
        setSubmitting(true);
        try {
            const data = await login(username.trim(), password);
            const role = data.roles?.[0];
            if (role === 'ADMIN') navigate('/admin', { replace: true });
            else if (role === 'LECTURER') navigate('/lecturer', { replace: true });
            else navigate('/student', { replace: true });
        } catch (err) {
            setError(getErrorMessage(err, 'Đăng nhập thất bại. Vui lòng kiểm tra lại tài khoản!'));
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div style={{
            display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '100vh',
            background: 'linear-gradient(135deg, #0f172a 0%, #1e3a8a 50%, #0d9488 100%)', padding: '20px'
        }}>
            <div className="fade-in" style={{
                padding: '40px', backgroundColor: 'white', borderRadius: '16px',
                boxShadow: '0 20px 60px rgba(0,0,0,0.3)', width: '100%', maxWidth: '410px'
            }}>
                <div style={{ textAlign: 'center', marginBottom: '28px' }}>
                    <div style={{
                        width: '68px', height: '68px', borderRadius: '18px',
                        background: 'linear-gradient(135deg, #1d4ed8, #0d9488)', color: 'white',
                        display: 'inline-flex', alignItems: 'center', justifyContent: 'center', marginBottom: '14px',
                        boxShadow: '0 8px 20px rgba(29,78,216,0.3)'
                    }}>
                        <FaGraduationCap size={36} />
                    </div>
                    <h2 style={{ margin: '0 0 6px 0', color: '#0f172a', fontSize: '24px' }}>Smart Education Platform</h2>
                    <p style={{ margin: 0, color: '#64748b', fontSize: '14px' }}>Cổng Quản trị Đào tạo &amp; Học tập Trực tuyến</p>
                </div>

                {error && (
                    <div style={{
                        backgroundColor: '#fef2f2', border: '1px solid #fecaca', color: '#b91c1c',
                        padding: '10px 14px', borderRadius: '8px', fontSize: '13px', marginBottom: '18px', fontWeight: 500
                    }}>
                        {error}
                    </div>
                )}

                <form onSubmit={handleLogin} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
                    <div>
                        <label style={{ display: 'block', fontSize: '13px', fontWeight: 600, color: '#334155', marginBottom: '6px' }}>
                            Tên đăng nhập
                        </label>
                        <div style={{ position: 'relative' }}>
                            <FaUser style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                            <input
                                type="text"
                                className="sep-input"
                                placeholder="VD: admin1, gv01, sv01..."
                                value={username}
                                onChange={(e) => setUsername(e.target.value)}
                                style={{ paddingLeft: '38px' }}
                                required
                                autoFocus
                            />
                        </div>
                    </div>

                    <div>
                        <label style={{ display: 'block', fontSize: '13px', fontWeight: 600, color: '#334155', marginBottom: '6px' }}>
                            Mật khẩu
                        </label>
                        <div style={{ position: 'relative' }}>
                            <FaLock style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                            <input
                                type={showPass ? 'text' : 'password'}
                                className="sep-input"
                                placeholder="Nhập mật khẩu..."
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                style={{ paddingLeft: '38px', paddingRight: '40px' }}
                                required
                            />
                            <button
                                type="button"
                                onClick={() => setShowPass((v) => !v)}
                                style={{
                                    position: 'absolute', right: '10px', top: '50%', transform: 'translateY(-50%)',
                                    background: 'none', border: 'none', color: '#64748b', cursor: 'pointer', padding: '4px'
                                }}
                                aria-label="Hiện/Ẩn mật khẩu"
                            >
                                {showPass ? <FaEyeSlash /> : <FaEye />}
                            </button>
                        </div>
                    </div>

                    <button
                        type="submit"
                        disabled={submitting}
                        className="sep-btn"
                        style={{
                            marginTop: '6px', padding: '12px',
                            background: 'linear-gradient(135deg, #1d4ed8, #0f766e)',
                            color: 'white', fontSize: '15px'
                        }}
                    >
                        {submitting ? 'Đang xác thực...' : 'ĐĂNG NHẬP HỆ THỐNG'}
                    </button>
                </form>
            </div>
        </div>
    );
}
