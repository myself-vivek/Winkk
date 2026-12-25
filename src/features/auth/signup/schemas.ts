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

export const PASSWORD_REGEX =
    /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%&])[A-Za-z\d@$!%*?&]{8,128}$/;

export const PASSWORD_CHECKS = [
    { label: '8–128 characters', test: (v: string) => v.length >= 8 && v.length <= 128 },
    { label: 'One uppercase letter', test: (v: string) => /[A-Z]/.test(v) },
    { label: 'One lowercase letter', test: (v: string) => /[a-z]/.test(v) },
    { label: 'One digit', test: (v: string) => /\d/.test(v) },
    { label: 'One special char from @$!%&', test: (v: string) => /[@$!%&]/.test(v) },
    {
        label: 'Only letters, digits, or @$!%*?&',
        test: (v: string) => v.length > 0 && /^[A-Za-z\d@$!%*?&]+$/.test(v),
    },
] as const;

export const signupAccountFormSchema = z
    .object({
        email: z.string().trim().min(1, 'Email is required').email('Not a valid email'),
        password: z
            .string()
            .min(8, 'Password must be between 8 and 128 characters')
            .max(128, 'Password must be between 8 and 128 characters')
            .regex(
                /^[A-Za-z\d@$!%*?&]+$/,
                'Only English letters, digits, and @$!%*?& are allowed',
            )
            .regex(
                PASSWORD_REGEX,
                'Include uppercase, lowercase, a digit, and at least one of @$!%&',
            ),
        confirmPassword: z.string().min(1, 'Please confirm your password'),
    })
    .refine((data) => data.password === data.confirmPassword, {
        path: ['confirmPassword'],
        message: 'Passwords do not match',
    });

export type SignupAccountFormValues = z.infer<typeof signupAccountFormSchema>;

export interface CreateAccountRequest {
    reservationId: string;
    email: string;
    password: string;
    deviceRequest: {
        deviceName: string;
        platform: 'web' | 'android' | 'ios' | 'desktop' | 'unknown';
        identityPublicKey: string;
        signupSignature: string;
    };
    sessionInfoRequest: {
        activeTabId: string;
        browserName: string;
        browserVersion: string;
        osName: string;
        osVersion: string;
    };
}

export const createAccountResponseSchema = z.object({
    data: z
        .object({
            userId: z.string().min(1),
            deviceId: z.string().min(1),
            nextStep: z.string().min(1),
            onboardingCompleted: z.boolean(),
        })
        .nullable(),
    apiError: z.unknown().nullable(),
    timestamp: z.string(),
});

export type CreateAccountResponse = z.infer<typeof createAccountResponseSchema>;