import { Link } from 'react-router';
import {
    Lock,
    MessageSquare,
    Plus,
    Search,
    Send,
    Settings,
    ShieldCheck,
} from 'lucide-react';
import BrandMark from '../home/components/BrandMark';
import { useAccountStore } from '../auth/accountStore.ts';
import LogoutButton from '../auth/LogoutButton';

const SKELETON_ROWS = [0, 1, 2, 3];

export default function ChatPlaceholderPage() {
    const deviceId = useAccountStore((s) => s.deviceId);
    const nextStep = useAccountStore((s) => s.nextStep);
    const shortDeviceId = deviceId ? deviceId.slice(0, 8) : null;

    return (
        <div className="flex h-full overflow-hidden bg-canvas text-foreground">
            {/* Sidebar */}
            <aside className="hidden w-80 shrink-0 flex-col border-r border-line bg-sidebar md:flex">
                <div className="flex items-center justify-between border-b border-line px-4 py-3.5">
                    <Link
                        to="/"
                        className="rounded-lg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
                    >
                        <BrandMark />
                    </Link>

                    <button
                        type="button"
                        disabled
                        aria-label="New chat (coming soon)"
                        title="Coming soon"
                        className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-line bg-elevated text-muted opacity-60"
                    >
                        <Plus size={16} aria-hidden="true" />
                    </button>
                </div>

                <div className="p-3">
                    <div className="relative">
                        <Search
                            size={15}
                            className="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-muted"
                            aria-hidden="true"
                        />
                        <input
                            type="text"
                            disabled
                            placeholder="Search conversations..."
                            aria-label="Search conversations"
                            className="w-full rounded-xl border border-line bg-canvas py-2 pr-3 pl-9 text-xs text-foreground placeholder:text-muted/60 disabled:opacity-60"
                        />
                    </div>
                </div>

                {/* Conversation list placeholder */}
                <div className="flex flex-1 flex-col gap-2 overflow-y-auto px-3 py-2">
                    <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-line bg-canvas/50 px-4 py-6 text-center">
                        <MessageSquare
                            size={20}
                            className="text-muted"
                            aria-hidden="true"
                        />
                        <p className="mt-2 text-xs font-medium text-foreground">
                            No conversations yet
                        </p>
                        <p className="mt-1 text-[11px] text-muted">
                            Your encrypted chats will appear here.
                        </p>
                    </div>

                    <div aria-hidden="true" className="mt-2 space-y-2 opacity-40">
                        {SKELETON_ROWS.map((row) => (
                            <div
                                key={row}
                                className="flex items-center gap-3 rounded-xl px-2.5 py-2"
                            >
                                <div className="h-10 w-10 shrink-0 rounded-full border border-line bg-elevated" />
                                <div className="min-w-0 flex-1 space-y-2">
                                    <div className="h-2.5 w-24 rounded-full bg-elevated" />
                                    <div className="h-2 w-40 rounded-full bg-elevated" />
                                </div>
                            </div>
                        ))}
                    </div>
                </div>

                {/* Device status footer */}
                <div className="flex items-center justify-between border-t border-line px-4 py-3">
                    <div className="flex min-w-0 items-center gap-2.5">
                        <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-badge text-success">
                            <ShieldCheck size={16} aria-hidden="true" />
                        </div>
                        <div className="min-w-0">
                            <p className="truncate text-xs font-medium text-foreground">
                                Device ready
                            </p>
                            <p className="truncate font-mono text-[11px] text-muted">
                                {shortDeviceId ? `ID: ${shortDeviceId}...` : 'Keys active'}
                            </p>
                        </div>
                    </div>

                    <div className="flex items-center gap-1">
                        <button
                            type="button"
                            disabled
                            aria-label="Settings (coming soon)"
                            title="Coming soon"
                            className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-muted opacity-60"
                        >
                            <Settings size={16} aria-hidden="true" />
                        </button>
                        <LogoutButton showLabel={false} className="h-8 w-8" />
                    </div>
                </div>
            </aside>

            {/* Main chat area */}
            <div className="flex min-w-0 flex-1 flex-col">
                <header className="flex items-center justify-between border-b border-line bg-elevated/60 px-5 py-3.5">
                    <div className="flex items-center gap-3">
                        <Link
                            to="/"
                            className="rounded-lg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent md:hidden"
                        >
                            <BrandMark />
                        </Link>
                        <h1 className="hidden font-display text-base font-semibold tracking-tight text-foreground md:block">
                            Chats
                        </h1>
                    </div>

                    <div className="flex items-center gap-2">
                        <span className="inline-flex items-center gap-1.5 rounded-full bg-badge px-2.5 py-1 text-xs font-medium text-success">
                            <Lock size={12} aria-hidden="true" />
                            E2EE ready
                        </span>
                        <LogoutButton
                            className="border border-line bg-canvas px-2.5 py-1 text-xs font-medium md:hidden"
                        />
                    </div>
                </header>

                <main className="flex flex-1 items-center justify-center overflow-y-auto px-6 py-12">
                    <div className="w-full max-w-sm rounded-2xl border border-line bg-elevated p-8 text-center shadow-lg">
                        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-badge text-success">
                            <ShieldCheck size={24} aria-hidden="true" />
                        </div>
                        <h2 className="mt-4 font-display text-xl font-bold tracking-tight text-foreground">
                            Your workspace is ready
                        </h2>
                        <p className="mt-2 text-sm text-muted">
                            Your device identity and encrypted backup are configured.
                            Real-time messaging will plug in here next.
                        </p>

                        <div className="mt-5 flex flex-wrap items-center justify-center gap-2 text-[11px]">
                            <span className="rounded-full bg-badge px-2.5 py-1 font-semibold text-badge-fg">
                                Status: {nextStep ?? 'COMPLETED'}
                            </span>
                            {shortDeviceId && (
                                <span className="rounded-full border border-line bg-canvas px-2.5 py-1 font-mono text-muted">
                                    Device {shortDeviceId}...
                                </span>
                            )}
                        </div>
                    </div>
                </main>

                {/* Composer stub */}
                <footer className="border-t border-line bg-elevated/40 px-4 py-3">
                    <div className="mx-auto flex max-w-3xl items-center gap-2.5 rounded-2xl border border-line bg-canvas px-3.5 py-2">
                        <input
                            type="text"
                            disabled
                            placeholder="Messaging is coming next..."
                            aria-label="Message input placeholder"
                            className="flex-1 bg-transparent text-sm text-foreground placeholder:text-muted/60 disabled:opacity-60"
                        />
                        <button
                            type="button"
                            disabled
                            aria-label="Send message (coming soon)"
                            className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-accent text-accent-fg opacity-50"
                        >
                            <Send size={16} aria-hidden="true" />
                        </button>
                    </div>
                </footer>
            </div>
        </div>
    );
}