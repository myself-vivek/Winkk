import { create } from "zustand";
import {createJSONStorage, persist} from "zustand/middleware";

export interface ActiveAccountMetadata{
    userId: string;
    deviceId: string;
    nextStep: string;
}

interface AccountState {
    userId: string | null;
    deviceId: string | null;
    nextStep: string | null;
    identityPublicKey: string | null;
    setActiveAccount: (metadata: ActiveAccountMetadata, identityPublicKey: string) => void;
    setIdentityPublicKey: (identityPublicKey: string | null) => void;
    setNextStep: (nextStep: string) => void;
    clearActiveAccount: () => void;
}

export const useAccountStore = create<AccountState>()(
    persist(
        (set) => ({
            userId: null,
            deviceId: null,
            nextStep: null,
            identityPublicKey: null,
            setActiveAccount: (metadata, identityPublicKey) =>
                set({
                    userId: metadata.userId,
                    deviceId: metadata.deviceId,
                    nextStep: metadata.nextStep,
                    identityPublicKey,
                }),
            setIdentityPublicKey: (identityPublicKey) => set({identityPublicKey}),
            setNextStep: (nextStep) => set({nextStep}),
            clearActiveAccount: () =>
                set({
                    userId: null,
                    deviceId: null,
                    nextStep: null,
                    identityPublicKey: null,
                }),
        }),
        {
            name: 'winkk-account',
            storage: createJSONStorage(() => localStorage),
            partialize: (state) => ({
                userId: state.userId,
                deviceId: state.deviceId,
                nextStep: state.nextStep,
            })
        }
    )
)