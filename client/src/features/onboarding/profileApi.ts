import {apiErrorEnvelopeSchema} from "../../shared/lib/apiError.ts";
import {apiFetch} from "../../shared/lib/apiFetch.ts";
import {profilePictureResponseSchema} from "./profileSchemas.ts";

export async function uploadProfilePicture(file: File): Promise<string>{
    const formData = new FormData();

    formData.append('file', file);

    const res = await apiFetch('/v1/profile/picture', {
        method: 'POST',
        body: formData,
    });

    const raw: unknown = await res.json().catch(() => null);

    if(!res.ok){
        const errParsed = apiErrorEnvelopeSchema.safeParse(raw);
        const message = errParsed.success ? errParsed.data.apiError.errorMessage
            : `Upload failed (${res.status})`;
        throw new Error(message);
    }

    const parsed = profilePictureResponseSchema.safeParse(raw);
    if (!parsed.success || !parsed.data.data?.profilePictureKey) {
        throw new Error('Unexpected response from server.');
    }

    return parsed.data.data.profilePictureKey;
}