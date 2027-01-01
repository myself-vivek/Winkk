import {z} from "zod";

export const MAX_PROFILE_PIC_BYTES = 10 * 1024 * 1024;
const ALLOWED_MIME_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp']);
const ALLOWED_EXTENSIONS = new Set(['jpg', 'jpeg', 'png', 'webp']);

export function validateProfilePictureFile(file: File): string | null{
    if(file.size > MAX_PROFILE_PIC_BYTES){
        return 'Image must be 10 MB or smaller.';
    }

    if(file.type && ALLOWED_MIME_TYPES.has(file.type.toLowerCase())){
        return null;
    }

    const ext = file.name.split('.').pop()?.toLowerCase() ?? '';
    if(!file.type && ALLOWED_EXTENSIONS.has(ext)){
        return null;
    }
    return 'Only JPG, PNG, or WebP images are allowed.';
}

export const profilePictureResponseSchema = z.object({
    data: z.object({
        profilePictureKey: z.string().min(1)
    })
        .nullable(),
    apiError: z.unknown().nullable(),
    timestamp: z.string(),
});

export const profileSetupFormSchema = z.object({
    firstName: z.string().trim().min(1, 'First name is required').max(50, 'Max 50 characters'),
    lastName: z.string().trim().min(1, 'Last name is required').max(50, 'Max 50 characters'),
    bio: z.string().trim().max(250, 'Max 250 characters').optional(),
});

export type ProfileSetupFormValues = z.infer<typeof profileSetupFormSchema>;

export interface ProfileSetupPayload {
    firstName: string;
    lastName: string;
    bio?: string;
    profilePictureKey?: string;
}

export const profileSetupSuccessPayloadSchema = z.object({
    nextStep: z.string().min(1),
});