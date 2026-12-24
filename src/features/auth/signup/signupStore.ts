import { create } from 'zustand';
import { createJSONStorage, persist} from "zustand/middleware";
import {set} from "zod";

interface SignupState {
    username: string;
    reservationId: string | null;
    setReservation: (username: string, reservationId: string | null) => void;
    clear: () => void;
}

export const useSignupStore = create<SignupState>()(
    persist(
        (set) =>({
            username: '',
            reservationId: null,
            setReservation: (username, reservationId) =>
                set({ username, reservationId }),
            clear: () => set({username: '', reservationId: null}),
        }),
        {
            name: 'winkk-signup',
            storage: createJSONStorage(() => sessionStorage)
        }
    )
)