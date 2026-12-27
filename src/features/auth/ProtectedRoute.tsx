import { useEffect, useState } from 'react';
import { Navigate, Outlet } from 'react-router';
import { Loader2 } from 'lucide-react';
import { refreshAccessToken } from './tokenRefresh';

type AuthStatus = 'checking' | 'authenticated' | 'unauthenticated' | 'error';

export default function ProtectedRoute() {
    const [status, setStatus] = useState<AuthStatus>('checking');
    const [attempt, setAttempt] = useState(0);

    useEffect(() => {
        let active = true;
        setStatus('checking');

        refreshAccessToken()
            .then((ok) => {
                if (!active) return;
                setStatus(ok ? 'authenticated' : 'unauthenticated');
            })
            .catch(() => {
                if (!active) return;
                setStatus('error');
            });

        return () => {
            active = false;
        };
    }, [attempt]);

    if (status === 'checking') {
        return (
            <main className="flex h-full items-center justify-center bg-canvas text-muted">
                <Loader2 size={22} className="animate-spin" aria-label="Checking session" />
            </main>
        );
    }

    if (status === 'error') {
        return (
            <main className="flex h-full flex-col items-center justify-center gap-3 bg-canvas px-6 text-foreground">
                <p className="text-sm text-muted">Could not reach the server. Please try again.</p>
                <button
                    type="button"
                    onClick={() => setAttempt((n) => n + 1)}
                    className="rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-accent-fg hover:bg-accent-hover"
                >
                    Retry
                </button>
            </main>
        );
    }

    if (status === 'unauthenticated') {
        return <Navigate to="/signup/username" replace />;
    }

    return <Outlet />;
}