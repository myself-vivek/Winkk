import { useRef, useState } from 'react';
import { LogOut } from 'lucide-react';
import { logout } from './tokenRefresh.ts';

interface LogoutButtonProps {
    className?: string;
    label?: string;
    showLabel?: boolean;
}

export default function LogoutButton({
                                         className = '',
                                         label = 'Log out',
                                         showLabel = true,
                                     }: LogoutButtonProps) {
    const clickedRef = useRef(false);
    const [isLoggingOut, setIsLoggingOut] = useState(false);

    const handleClick = () => {
        if (clickedRef.current) return;
        clickedRef.current = true;
        setIsLoggingOut(true);
        logout();
    };

    return (
        <button
            type="button"
            onClick={handleClick}
            disabled={isLoggingOut}
            aria-label={showLabel ? undefined : label}
            title={showLabel ? undefined : label}
            className={`inline-flex items-center justify-center gap-1.5 rounded-lg text-muted transition-colors hover:bg-canvas hover:text-danger disabled:opacity-60 ${className}`}
        >
            <LogOut size={16} aria-hidden="true" />
            {showLabel && <span>{label}</span>}
        </button>
    );
}