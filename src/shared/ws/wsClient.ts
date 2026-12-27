import { onSessionExpired, refreshAccessToken } from '../../features/auth/tokenRefresh';

export interface WsMessage<TPayload = unknown> {
    type: string;
    requestId?: string;
    payload?: TPayload;
    error?: string;
}

interface PendingRequest {
    successType: string;
    failureType: string;
    resolve: (message: WsMessage) => void;
    reject: (error: Error) => void;
    timer: ReturnType<typeof setTimeout>;
}

interface SendRequestOptions<TPayload> {
    type: string;
    payload: TPayload;
    requestId?: string;
    successType: string;
    failureType: string;
    timeoutMs?: number;
}

type WsMessageListener = (message: WsMessage) => void;

const MAX_RECONNECT_ATTEMPTS = 5;
const BASE_RECONNECT_MS = 1_000;
const MAX_RECONNECT_MS = 30_000;
const DEFAULT_REQUEST_TIMEOUT_MS = 15_000;

function createWebSocketUrl(): string {
    const url = new URL('/v1/ws', window.location.href);
    url.protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    return url.toString();
}

class WinkkWsClient {
    private socket: WebSocket | null = null;
    private connectPromise: Promise<void> | null = null;
    private manualClose = false;
    private shouldReconnect = true;
    private reconnectAttempts = 0;
    private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
    private pending = new Map<string, PendingRequest>();
    private listeners = new Set<WsMessageListener>();

    constructor() {
        onSessionExpired(() => {
            this.shouldReconnect = false;
            this.clearReconnectTimer();
            this.rejectAllPending(new Error('Session expired'));
            this.socket?.close();
            this.socket = null;
        });
    }

    subscribe(listener: WsMessageListener): () => void {
        this.listeners.add(listener);
        return () => {
            this.listeners.delete(listener);
        };
    }

    connect(options?: { skipRefresh?: boolean }): Promise<void> {
        if (this.socket?.readyState === WebSocket.OPEN) {
            return Promise.resolve();
        }
        if (this.connectPromise) {
            return this.connectPromise;
        }

        this.manualClose = false;
        this.shouldReconnect = true;
        this.clearReconnectTimer();

        this.connectPromise = (async () => {
            if (!options?.skipRefresh) {
                const ok = await refreshAccessToken();
                if (!ok) {
                    this.shouldReconnect = false;
                    throw new Error('Session expired');
                }
            }

            await this.openSocket();
        })().finally(() => {
            this.connectPromise = null;
        });

        return this.connectPromise;
    }

    disconnect(): void {
        this.manualClose = true;
        this.shouldReconnect = false;
        this.clearReconnectTimer();
        this.rejectAllPending(new Error('WebSocket closed'));
        this.socket?.close(1000, 'Client disconnect');
        this.socket = null;
    }

    async sendRequest<TPayload, TResponsePayload = unknown>(
        options: SendRequestOptions<TPayload>,
    ): Promise<WsMessage<TResponsePayload>> {
        await this.connect();

        const socket = this.socket;
        if (!socket || socket.readyState !== WebSocket.OPEN) {
            throw new Error('WebSocket connection is not open.');
        }

        const requestId = options.requestId ?? crypto.randomUUID();
        const timeoutMs = options.timeoutMs ?? DEFAULT_REQUEST_TIMEOUT_MS;

        return new Promise<WsMessage<TResponsePayload>>((resolve, reject) => {
            const timer = setTimeout(() => {
                this.pending.delete(requestId);
                reject(new Error('Request timed out. Please try again.'));
            }, timeoutMs);

            this.pending.set(requestId, {
                successType: options.successType,
                failureType: options.failureType,
                resolve: resolve as (message: WsMessage) => void,
                reject,
                timer,
            });

            try {
                socket.send(
                    JSON.stringify({
                        type: options.type,
                        requestId,
                        payload: options.payload,
                    }),
                );
            } catch (err) {
                clearTimeout(timer);
                this.pending.delete(requestId);
                reject(err instanceof Error ? err : new Error('Failed to send WebSocket message.'));
            }
        });
    }

    private openSocket(): Promise<void> {
        return new Promise<void>((resolve, reject) => {
            const ws = new WebSocket(createWebSocketUrl());
            this.socket = ws;
            let settled = false;

            ws.onopen = () => {
                if (this.socket !== ws) return;
                settled = true;
                this.reconnectAttempts = 0;
                resolve();
            };

            ws.onmessage = (event) => {
                if (this.socket !== ws || typeof event.data !== 'string') return;
                this.handleMessage(event.data);
            };

            ws.onerror = () => {
                // Browser hides handshake status; actual failure is handled in onclose
            };

            ws.onclose = () => {
                if (this.socket !== ws) return;
                this.socket = null;
                this.rejectAllPending(new Error('Connection lost. Please try again.'));

                if (!settled) {
                    settled = true;
                    reject(new Error('Could not establish WebSocket connection.'));
                }

                if (!this.manualClose && this.shouldReconnect) {
                    this.scheduleReconnect();
                }
            };
        });
    }

    private handleMessage(raw: string): void {
        let parsed: unknown;
        try {
            parsed = JSON.parse(raw);
        } catch {
            return;
        }

        if (!parsed || typeof parsed !== 'object' || !('type' in parsed)) return;
        const msg = parsed as WsMessage;
        if (typeof msg.type !== 'string') return;

        if (typeof msg.requestId === 'string') {
            const entry = this.pending.get(msg.requestId);
            if (entry) {
                if (msg.type === entry.successType) {
                    clearTimeout(entry.timer);
                    this.pending.delete(msg.requestId);
                    entry.resolve(msg);
                    return;
                }
                if (msg.type === entry.failureType) {
                    clearTimeout(entry.timer);
                    this.pending.delete(msg.requestId);
                    entry.reject(new Error(msg.error?.trim() || 'Unable to process your request.'));
                    return;
                }
            }
        }

        for (const listener of this.listeners) {
            listener(msg);
        }
    }

    private scheduleReconnect(): void {
        if (this.reconnectTimer || this.reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) return;

        const delay = Math.min(BASE_RECONNECT_MS * 2 ** this.reconnectAttempts, MAX_RECONNECT_MS);
        this.reconnectAttempts += 1;

        this.reconnectTimer = setTimeout(() => {
            this.reconnectTimer = null;
            void this.connect().catch(() => {
                // If session expired, onSessionExpired already disabled shouldReconnect.
                // Otherwise onclose/next action handles retries.
            });
        }, delay);
    }

    private clearReconnectTimer(): void {
        if (this.reconnectTimer) {
            clearTimeout(this.reconnectTimer);
            this.reconnectTimer = null;
        }
    }

    private rejectAllPending(error: Error): void {
        for (const entry of this.pending.values()) {
            clearTimeout(entry.timer);
            entry.reject(error);
        }
        this.pending.clear();
    }
}

export const wsClient = new WinkkWsClient();