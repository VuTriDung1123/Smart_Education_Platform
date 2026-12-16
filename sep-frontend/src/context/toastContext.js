import { createContext, useContext } from 'react';

export const ToastContext = createContext(null);

export const useToast = () => {
    const ctx = useContext(ToastContext);
    if (!ctx) {
        return {
            success: (msg) => console.log(msg),
            error: (msg) => console.error(msg),
            info: (msg) => console.info(msg),
            warning: (msg) => console.warn(msg),
        };
    }
    return ctx;
};
