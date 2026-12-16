import { useCallback, useMemo, useState } from 'react';
import { ToastContext } from './toastContext';

export default function ToastProvider({ children }) {
    const [toasts, setToasts] = useState([]);

    const removeToast = useCallback((id) => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
    }, []);

    const pushToast = useCallback((message, type = 'info') => {
        const id = Date.now() + Math.random();
        setToasts((prev) => [...prev, { id, message, type }]);
        setTimeout(() => removeToast(id), 4000);
    }, [removeToast]);

    const value = useMemo(() => ({
        success: (msg) => pushToast(msg, 'success'),
        error: (msg) => pushToast(msg, 'error'),
        info: (msg) => pushToast(msg, 'info'),
        warning: (msg) => pushToast(msg, 'warning'),
    }), [pushToast]);

    return (
        <ToastContext.Provider value={value}>
            {children}
            <div className="sep-toast-container">
                {toasts.map((t) => (
                    <div key={t.id} className={`sep-toast sep-toast-${t.type}`}>
                        <span>{t.message}</span>
                        <button
                            onClick={() => removeToast(t.id)}
                            style={{ background: 'none', border: 'none', color: 'white', cursor: 'pointer', fontWeight: 'bold', fontSize: '16px', padding: 0 }}
                        >
                            ×
                        </button>
                    </div>
                ))}
            </div>
        </ToastContext.Provider>
    );
}
