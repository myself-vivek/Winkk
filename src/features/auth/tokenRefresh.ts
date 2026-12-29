import {queryClient} from "../../app/queryClient.ts";
import {router} from "../../app/router.tsx";
import {apiErrorEnvelopeSchema} from "../../shared/lib/apiError.ts";
import {useAccountStore} from "./accountStore.ts";

const UNAUTHENTICATED_REDIRECT = '/signup/username';

type SessionExpiredListener = () => void;
const sessionExpiredListeners = new Set<SessionExpiredListener>();

export function onSessionExpired(listener: SessionExpiredListener): () => void {
    sessionExpiredListeners.add(listener);
    return ()=> {
        sessionExpiredListeners.delete(listener);
    }
}

let refreshPromise: Promise<boolean> | null = null;

function handleUnauthenticated(){
    useAccountStore.getState().clearActiveAccount();
    queryClient.clear();

    for(const listener of sessionExpiredListeners){
        listener();
    }

    if (router.state.location.pathname !== UNAUTHENTICATED_REDIRECT) {
        void router.navigate(UNAUTHENTICATED_REDIRECT, { replace: true });
    }
}

let sessionCheckPromise: Promise<boolean> | null = null;

export async function ensureSession(): Promise<boolean> {
    if(refreshPromise){
        return refreshPromise;
    }

    if(!sessionCheckPromise){
        sessionCheckPromise = (async ()=>{
            const res = await fetch('/v1/account/me',{
                method: 'GET',
                credentials: 'include'
            });

            if(res.status === 204){
                return true;
            }

            if(res.status === 401){
                return refreshAccessToken();
            }

            throw new Error(`Session check failed (${res.status})`);
        })().finally(()=>{
            sessionCheckPromise = null;
        })
    }
    return sessionCheckPromise;
}

export async function refreshAccessToken(): Promise<boolean>{
    if(!refreshPromise){
        refreshPromise = (async ()=>{
            const res = await fetch('/v1/account/refresh', {
                method: 'POST',
                credentials: 'include'
            });
            if(res.status === 204){
                return true;
            }

            if (res.status === 401) {
                const raw: unknown = await res.json().catch(() => null);
                apiErrorEnvelopeSchema.safeParse(raw);
                handleUnauthenticated();
                return false;
            }

            throw new Error(`Token refresh failed (${res.status})`);
        })().finally(() => {
            refreshPromise = null;
        });
    }
    return refreshPromise;
}