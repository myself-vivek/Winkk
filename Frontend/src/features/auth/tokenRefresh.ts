import { queryClient } from '../../app/queryClient.ts';
import { router } from '../../app/router.tsx';
import { apiErrorEnvelopeSchema } from '../../shared/lib/apiError.ts';
import { useAccountStore } from './accountStore.ts';
import { broadcastLogout,releaseTabClaim, subscribeToRemoteLogout } from './authBroadcast.ts';

const API_BASE_PATH = '/v1';
const LOGOUT_ENDPOINT = `${API_BASE_PATH}/account/logout`;
const UNAUTHENTICATED_REDIRECT = '/signup/username';
const PENDING_PFP_SESSION_KEY = 'winkk-profile-picture-key';
const PROTECTED_PATH_PREFIXES = ['/onboarding', '/chat'];

type SessionExpiredListener = () => void;
const sessionExpiredListeners = new Set<SessionExpiredListener>();

export function onSessionExpired(listener: SessionExpiredListener): () => void {
    sessionExpiredListeners.add(listener);
    return () => {
        sessionExpiredListeners.delete(listener);
    };
}

let refreshPromise: Promise<boolean> | null = null;
let sessionCheckPromise: Promise<boolean> | null = null;
let authEpoch = 0;
let logoutInProgress = false;

// Re-enable logout after a new session starts in the same tab.
useAccountStore.subscribe((state, prevState) => {
    if (!prevState.userId && state.userId) {
        logoutInProgress = false;
    }
});

function isProtectedPath(pathname: string): boolean {
    return PROTECTED_PATH_PREFIXES.some(
        (prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`),
    );
}

function clearPendingSessionStorage(): void {
    try {
        sessionStorage.removeItem(PENDING_PFP_SESSION_KEY);
    } catch {
        // Ignore storage errors so logout cleanup always finishes.
    }
}

function clearAccountStorage(): void {
    useAccountStore.getState().clearActiveAccount();
    try {
        useAccountStore.persist.clearStorage();
    } catch {
        // Ignore storage errors so logout cleanup always finishes.
    }
}

function clearQueryState(): void {
    void queryClient.cancelQueries();
    queryClient.clear();
}

function performLocalCleanup(options: {
    broadcast: boolean;
    alwaysRedirect: boolean;
}): void {
    const pathname = router.state.location.pathname;
    const hadActiveAccount = Boolean(useAccountStore.getState().userId);

    authEpoch += 1;
    refreshPromise = null;
    sessionCheckPromise = null;
    releaseTabClaim();

    // 1. Disconnect WebSocket and drop listeners before clearing state.
    for (const listener of sessionExpiredListeners) {
        listener();
    }

    // 2. Clear Zustand state, winkk-account localStorage key, and temporary sessionStorage.
    // IndexedDB (winkk-keys) is intentionally preserved on ordinary logout.
    clearAccountStorage();
    clearPendingSessionStorage();

    // 3. Cancel in-flight fetches and clear cached queries/mutations.
    clearQueryState();

    // 4. Notify other tabs without broadcasting tokens or private-key material.
    if (options.broadcast) {
        broadcastLogout();
    }

    // 5. Redirect away from authenticated/protected views via React Router.
    const shouldRedirect =
        options.alwaysRedirect || hadActiveAccount || isProtectedPath(pathname);

    if (shouldRedirect && pathname !== UNAUTHENTICATED_REDIRECT) {
        void router.navigate(UNAUTHENTICATED_REDIRECT, { replace: true });
    }
}

subscribeToRemoteLogout(() => {
    if (logoutInProgress) return;
    logoutInProgress = true;
    performLocalCleanup({ broadcast: false, alwaysRedirect: false });
});

function handleUnauthenticated(): void {
    if (logoutInProgress) return;
    logoutInProgress = true;
    performLocalCleanup({ broadcast: true, alwaysRedirect: true });
}

export function logout(): void {
    if (logoutInProgress) return;
    logoutInProgress = true;

    // Fire-and-forget POST using raw fetch so errors never trigger token refresh.
    const logoutRequest = fetch(LOGOUT_ENDPOINT, {
        method: 'POST',
        credentials: 'include',
        keepalive: true,
    });
    void logoutRequest.catch(() => {
        // Logout cleanup must continue even if the network request fails.
    });

    performLocalCleanup({ broadcast: true, alwaysRedirect: true });
}

export async function ensureSession(): Promise<boolean> {
    if (refreshPromise) {
        return refreshPromise;
    }

    if (!sessionCheckPromise) {
        const requestEpoch = authEpoch;
        const currentPromise = (async () => {
            const res = await fetch(`${API_BASE_PATH}/account/me`, {
                method: 'GET',
                credentials: 'include',
            });

            if (requestEpoch !== authEpoch) {
                return false;
            }

            if (res.status === 204) {
                return true;
            }

            if (res.status === 401) {
                return refreshAccessToken();
            }

            throw new Error(`Session check failed (${res.status})`);
        })().finally(() => {
            if (sessionCheckPromise === currentPromise) {
                sessionCheckPromise = null;
            }
        });

        sessionCheckPromise = currentPromise;
    }

    return sessionCheckPromise;
}

export async function refreshAccessToken(): Promise<boolean> {
    if (!refreshPromise) {
        const requestEpoch = authEpoch;
        const currentPromise = (async () => {
            const res = await fetch(`${API_BASE_PATH}/account/refresh`, {
                method: 'POST',
                credentials: 'include',
            });

            if (requestEpoch !== authEpoch) {
                return false;
            }

            if (res.status === 204) {
                return true;
            }

            if (res.status === 401) {
                const raw: unknown = await res.json().catch(() => null);
                apiErrorEnvelopeSchema.safeParse(raw);
                if (requestEpoch !== authEpoch) {
                    return false;
                }
                handleUnauthenticated();
                return false;
            }

            throw new Error(`Token refresh failed (${res.status})`);
        })().finally(() => {
            if (refreshPromise === currentPromise) {
                refreshPromise = null;
            }
        });

        refreshPromise = currentPromise;
    }

    return refreshPromise;
}