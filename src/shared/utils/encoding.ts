export function bytesToBase64(bytes: Uint8Array): string{
    let binary = '';
    for(const byte of bytes) {
        binary += String.fromCharCode(byte);
    }
    return btoa(binary);
}

export function base64ToBytes(input: string): Uint8Array<ArrayBuffer>{
    const trimmed = input.trim();
    if(!trimmed || trimmed.length % 4 !== 0 || !/^[A-Za-z0-9+/]+={0,2}$/.test(trimmed)){
        throw new Error('Invalid Base64 string.');
    }

    let binary: string;
    try{
        binary = atob(trimmed);
    } catch {
        throw new Error('Invalid Base64 encoding.');
    }

    const bytes = new Uint8Array(new ArrayBuffer(binary.length));
    for(let i = 0; i < bytes.length; i++){
        bytes[i] = binary.charCodeAt(i);
    }

    if (bytesToBase64(bytes) !== trimmed) {
        throw new Error('Invalid Base64 encoding.');
    }

    return bytes;
}

export function bytesToBase64Url(bytes: Uint8Array): string{
    return bytesToBase64(bytes)
        .replace(/\+/g, '-')
        .replace(/\//g, '_')
        .replace(/=+$/, '');
}

export function base64UrlToBytes(input: string): Uint8Array<ArrayBuffer> {
    const trimmed = input.trim();
    if (!trimmed || !/^[A-Za-z0-9_-]+$/.test(trimmed)) {
        throw new Error('Invalid Base64URL string.');
    }

    const base64 = trimmed.replace(/-/g, '+').replace(/_/g, '/');
    const padLength = (4 - (base64.length % 4)) % 4;
    if (padLength === 3) {
        throw new Error('Invalid Base64URL length.');
    }

    let binary: string;
    try {
        binary = atob(base64 + '='.repeat(padLength));
    } catch {
        throw new Error('Invalid Base64URL encoding.');
    }

    const bytes = new Uint8Array(new ArrayBuffer(binary.length));
    for (let i = 0; i < binary.length; i += 1) {
        bytes[i] = binary.charCodeAt(i);
    }

    if (bytesToBase64Url(bytes) !== trimmed) {
        throw new Error('Invalid Base64URL encoding.');
    }
    return bytes;
}