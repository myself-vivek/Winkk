import { useSyncExternalStore } from 'react';

export type Theme = 'light' | 'dark';

const DARK_MODE_QUERY = '(prefers-color-scheme: dark)';

function subscribe(onStoreChange: () => void): () => void {
    const mediaQuery = window.matchMedia(DARK_MODE_QUERY);
    mediaQuery.addEventListener('change', onStoreChange);
    return () => mediaQuery.removeEventListener('change', onStoreChange);
}

function getSnapshot(): Theme {
    return window.matchMedia(DARK_MODE_QUERY).matches ? 'dark' : 'light';
}

function getServerSnapshot(): Theme {
    return 'light';
}

export function useSystemTheme(): Theme {
    return useSyncExternalStore(subscribe, getSnapshot, getServerSnapshot);
}