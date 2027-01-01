import {refreshAccessToken} from "../../features/auth/tokenRefresh.ts";

export async function apiFetch(input: string | URL, init: RequestInit = {}): Promise<Response> {
    const requestInit: RequestInit = {
        ...init,
        credentials: 'include',
    };
    const res = await fetch(input, requestInit);
    if(res.status !== 401){
        return res;
    }

    const refreshed = await refreshAccessToken();
    if(!refreshed){
        throw new Error('Session expired');
    }
    return fetch(input, requestInit);
}