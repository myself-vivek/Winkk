import {z} from 'zod'

export const recoverySetupSuccessPayloadSchema = z.object({
    nextStep: z.literal('COMPLETED')
});

export type RecoverySetupSuccessPayload = z.infer<
    typeof recoverySetupSuccessPayloadSchema
>;