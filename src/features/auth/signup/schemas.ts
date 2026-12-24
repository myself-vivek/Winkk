import { z } from "zod";

export const usernameFormSchema = z.object({
    username: z
        .string()
        .min(3, 'Use at least 3 characters')
        .max(24, 'Use at least 24 characters')
        .regex(/^[a-zA-Z0-9._]+$/, 'Only letters, numbers, dots, and underscores')
});

export type UsernameFormValues = z.infer<typeof usernameFormSchema>;

export const checkUsernameResponseSchema = z.object({
    data: z
        .object({
            result: z.boolean(),
            reservationId: z.string().nullable().optional()
        })
        .nullable(),
    apiError: z.unknown().nullable(),
    timestamp: z.string()
});

export type CheckUsernameResponse = z.infer<typeof checkUsernameResponseSchema>;