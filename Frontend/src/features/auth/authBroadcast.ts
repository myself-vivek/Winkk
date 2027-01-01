const AUTH_CHANNEL_NAME = 'winkk-auth';

type AuthBroadcastMessage =
    | { type: 'LOGOUT' }
    | { type: 'TAB_CLAIMED'; tabId: string; claimedAt: number };

type AuthLogoutListener = () => void;
type TabDisplacedListener = (displaced: boolean) => void;

const TAB_ID =
    typeof globalThis.crypto?.randomUUID === 'function'
        ? globalThis.crypto.randomUUID()
        : `${Date.now()}-${Math.random().toString(36).slice(2)}`;

let authChannel: BroadcastChannel | null = null;
const logoutListeners = new Set<AuthLogoutListener>();
const displacedListeners = new Set<TabDisplacedListener>();

let hasClaimed = false;
let tabDisplaced = false;
let myClaimedAt = 0;
let lastClaimedAt = 0;

function notifyDisplacedListeners(): void {
    for (const listener of displacedListeners) {
        listener(tabDisplaced);
    }
}

function isTabClaimedMessage(
    data: unknown,
): data is { type: 'TAB_CLAIMED'; tabId: string; claimedAt: number } {
    return (
        Boolean(data) &&
        typeof data === 'object' &&
        (data as { type?: unknown }).type === 'TAB_CLAIMED' &&
        typeof (data as { tabId?: unknown }).tabId === 'string' &&
        typeof (data as { claimedAt?: unknown }).claimedAt === 'number' &&
        Number.isFinite((data as { claimedAt: number }).claimedAt)
    );
}

function getAuthChannel(): BroadcastChannel | null {
    if (typeof BroadcastChannel === 'undefined') {
        return null;
    }

    if (!authChannel) {
        authChannel = new BroadcastChannel(AUTH_CHANNEL_NAME);
        authChannel.onmessage = (event: MessageEvent<unknown>) => {
            const data = event.data;
            if (!data || typeof data !== 'object') return;

            if ((data as { type?: unknown }).type === 'LOGOUT') {
                for (const listener of logoutListeners) {
                    listener();
                }
                return;
            }

            if (isTabClaimedMessage(data)) {
                if (data.tabId === TAB_ID) return;

                lastClaimedAt = Math.max(lastClaimedAt, data.claimedAt);

                if (!hasClaimed || tabDisplaced) return;

                const incomingWins =
                    data.claimedAt > myClaimedAt ||
                    (data.claimedAt === myClaimedAt && data.tabId > TAB_ID);

                if (incomingWins) {
                    tabDisplaced = true;
                    notifyDisplacedListeners();
                }
            }
        };
    }

    return authChannel;
}

export function subscribeToRemoteLogout(listener: AuthLogoutListener): () => void {
    getAuthChannel();
    logoutListeners.add(listener);
    return () => {
        logoutListeners.delete(listener);
    };
}

export function broadcastLogout(): void {
    try {
        const channel = getAuthChannel();
        if (!channel) return;
        const message: AuthBroadcastMessage = { type: 'LOGOUT' };
        channel.postMessage(message);
    } catch {
        // Cross-tab sync is best-effort; local logout must still complete.
    }
}

export function subscribeToTabDisplaced(listener: TabDisplacedListener): () => void {
    getAuthChannel();
    displacedListeners.add(listener);
    return () => {
        displacedListeners.delete(listener);
    };
}

export function isTabDisplaced(): boolean {
    return tabDisplaced;
}

export function claimActiveTab(): void {
    const channel = getAuthChannel();
    const nextClaimedAt = Math.max(Date.now(), lastClaimedAt + 1);
    const wasDisplaced = tabDisplaced;

    hasClaimed = true;
    tabDisplaced = false;
    myClaimedAt = nextClaimedAt;
    lastClaimedAt = nextClaimedAt;

    if (wasDisplaced) {
        notifyDisplacedListeners();
    }

    try {
        if (!channel) return;
        const message: AuthBroadcastMessage = {
            type: 'TAB_CLAIMED',
            tabId: TAB_ID,
            claimedAt: nextClaimedAt,
        };
        channel.postMessage(message);
    } catch {
        // Best-effort cross-tab claim.
    }
}

export function ensureTabClaimed(): void {
    if (!hasClaimed && !tabDisplaced) {
        claimActiveTab();
    }
}

export function releaseTabClaim(): void {
    const wasDisplaced = tabDisplaced;
    hasClaimed = false;
    tabDisplaced = false;
    myClaimedAt = 0;

    if (wasDisplaced) {
        notifyDisplacedListeners();
    }
}

export function getTabId(): string {
    return TAB_ID;
}