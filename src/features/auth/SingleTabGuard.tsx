import { useEffect, useSyncExternalStore } from 'react';
import { Outlet } from 'react-router';
import { MonitorSmartphone } from 'lucide-react';
import BrandMark from '../home/components/BrandMark';
import { wsClient } from '../../shared/ws/wsClient';
import {
    claimActiveTab,
    ensureTabClaimed,
    isTabDisplaced,
    subscribeToTabDisplaced,
} from './authBroadcast';

function getServerSnapshot(): boolean {
    return false;
}

export default function SingleTabGuard() {
    const displaced = useSyncExternalStore(
        subscribeToTabDisplaced,
        isTabDisplaced,
        getServerSnapshot,
    );

    useEffect(() => {
        ensureTabClaimed();
    }, []);

    const handleUseHere = () => {
        claimActiveTab();
        void wsClient.connect().catch(() => {
            // If session expired while inactive, tokenRefresh handles redirecting.
        });
    };

    if (!displaced) {
        return <Outlet />;
    }

    return (
        <div className="flex h-full flex-col overflow-y-auto bg-canvas text-foreground">
            <header className="flex items-center justify-between px-6 py-5">
                <BrandMark />
            </header>

            <main className="flex flex-1 items-center justify-center px-6 pb-16">
                <div className="w-full max-w-md rounded-2xl border border-line bg-elevated p-8 text-center shadow-lg">
                    <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-badge text-badge-fg">
                        <MonitorSmartphone size={24} aria-hidden="true" />
                    </div>

                    <h1 className="mt-4 font-display text-2xl font-bold tracking-tight text-foreground">
                        Winkk is open in another tab
                    </h1>
                    <p className="mt-2 text-sm leading-relaxed text-muted">
                        To keep your encrypted chats in sync, Winkk can only be active in
                        one tab at a time. Click &ldquo;Use here&rdquo; to continue in this
                        tab.
                    </p>

                    <button
                        type="button"
                        onClick={handleUseHere}
                        className="mt-6 inline-flex w-full items-center justify-center rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                    >
                        Use here
                    </button>

                    <p className="mt-3 text-[11px] text-muted">
                        Your session and device encryption keys stay safe. Switching back
                        only pauses the other tab.
                    </p>
                </div>
            </main>
        </div>
    );
}