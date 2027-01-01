import {z} from "zod";

export const apiErrorSchema = z.object({
    errorCode: z.string(),
    errorMessage: z.string(),
    httpStatus: z.number(),
});

export const apiErrorEnvelopeSchema = z.object({
    data: z.null(),
    apiError: apiErrorSchema,
    timestamp: z.string(),
});

export type ApiError = z.infer<typeof apiErrorSchema>;