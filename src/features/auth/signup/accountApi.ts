import {
    checkUsernameResponseSchema,
    type CheckUsernameResponse,
    type CreateAccountRequest,
    type CreateAccountResponse, createAccountResponseSchema
} from "./schemas.ts";

function getApiErrorMessage(apiError: unknown): string | null{

    if(typeof apiError === 'string') return apiError;

    if(apiError && typeof apiError === 'object' && 'errorMessage' in apiError){
        const msg = (apiError as {errorMessage?: unknown}).errorMessage;
        if(typeof msg === 'string') return msg;
    }
    return null;
}

export async function checkUsername(username: string): Promise<CheckUsernameResponse>{
    const res = await fetch('/v1/account/check',{
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({Username: username}),
    });

    const raw: unknown = await res.json().catch(() => null);
    const parsed = checkUsernameResponseSchema.safeParse(raw);

    if(!res.ok){
        const errMsg = parsed.success ? getApiErrorMessage(parsed.data.apiError) : null;
        throw new Error(errMsg ?? `Request failed (${res.status})`);
    }

    if (!parsed.success) {
        throw new Error('Unexpected response from server');
    }

    return parsed.data;
}

export async function createAccount(
    payload: CreateAccountRequest
): Promise<CreateAccountResponse> {
    const res = await fetch('/v1/account/create-account',{
        method: 'POST',
        credentials: 'include',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify(payload),
    });

    const raw: unknown = await res.json().catch(() => null);
    const parsed = createAccountResponseSchema.safeParse(raw);

    if(!res.ok){
        const errMsg = parsed.success ? getApiErrorMessage(parsed.data.apiError) : null;
        throw new Error(errMsg ?? `Request failed (${res.status})`);
    }

    if (!parsed.success || !parsed.data.data) {
        throw new Error('Unexpected response from server');
    }
    return parsed.data;

}