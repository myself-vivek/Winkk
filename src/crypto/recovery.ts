import {base64UrlToBytes, bytesToBase64, bytesToBase64Url} from "../shared/utils/encoding.ts";
import {getDeviceKey, getOrSavePendingSignedPreKey, getSignedPreKey,
    type DeviceKeyRecord, type SignedPreKeyRecord } from "./keyStore.ts";

export const INITIAL_SIGNED_PREKEY_ID = 1;
export const BACKUP_VERSION = 1;
export const RECOVERY_KEY_BYTE_LENGTH = 32;
const HKDF_SALT_BYTE_LENGTH = 32;
const AES_GCM_NONCE_BYTE_LENGTH = 12;
const AES_GCM_TAG_LENGTH_BITS = 128;
const X25519_PUBLIC_KEY_BYTE_LENGTH = 32;
const ED25519_SIGNATURE_BYTE_LENGTH = 64;
const MIN_CIPHERTEXT_BYTES = 16;
const MAX_CIPHERTEXT_BYTES = 48 * 1024;
const HKDF_INFO_DEVICE_KEY_BACKUP = 'winkk:device-key-backup:v1';

export class SignedPreKeyAlreadyActiveError extends Error {
    constructor(keyId: number) {
        super(`Signed prekey ${keyId} is already active for this device.`);
        this.name = 'SignedPreKeyAlreadyActiveError';
    }
}

export interface DeviceKeyBackupBundleV1 {
    version: 1;
    kind: 'winkk-device-key-backup';
    userId: string;
    deviceId: string;
    signedPreKey: {
        keyId: number;
        algorithm: 'X25519';
        purpose: 'SIGNED_PREKEY';
        publicKeyFormat: 'raw';
        publicKey: string;
        privateKeyFormat: 'pkcs8';
        privateKey: string;
    };
    createdAt: number;
}

export interface RecoverySetupPayload {
    signedPreKeyId: number;
    signedPreKeyPublicKey: string;
    signedPreKeySignature: string;
    encryptedPrivateKeyBackup: string;
    backupNonce: string;
    backupSalt: string;
    backupVersion: 1;
}

export interface PreparedRecoverySetupRequest {
    requestId: string;
    signedPreKeyId: number;
    payload: RecoverySetupPayload;
}

function assertRecoveryCryptoAvailable(): void {
    if (
        !window.isSecureContext ||
        !globalThis.crypto?.subtle ||
        typeof globalThis.crypto.getRandomValues !== 'function'
    ) {
        throw new Error('Web Crypto API requires HTTPS or localhost.');
    }
}

function assertValidKeyId(keyId: number): void {
    if (!Number.isInteger(keyId) || keyId <= 0) {
        throw new Error('Signed prekey ID must be a positive integer.');
    }
}

function assertNonEmptyId(value: string, label: string): void {
    if (!value.trim()) {
        throw new Error(`Missing ${label} for recovery setup.`);
    }
}

export function generateRecoveryKey():string {
    assertRecoveryCryptoAvailable();
    const bytes = new Uint8Array(new ArrayBuffer(RECOVERY_KEY_BYTE_LENGTH));
    crypto.getRandomValues(bytes);
    try{
        return bytesToBase64Url(bytes);
    } finally {
        bytes.fill(0);
    }
}

export function decodeRecoveryKey(recoveryKey: string): Uint8Array<ArrayBuffer> {
    const bytes = base64UrlToBytes(recoveryKey);
    if (bytes.byteLength !== RECOVERY_KEY_BYTE_LENGTH) {
        bytes.fill(0);
        throw new Error('Recovery Key must decode to exactly 32 bytes (256 bits).');
    }
    return bytes;
}

export function recoveryKeysMatch(expected: string, entered: string): boolean{
    const normalizedExpected = expected.trim();
    const normalizedEntered = entered.trim();

    if (!normalizedExpected || normalizedExpected !== normalizedEntered) {
        return false;
    }
    try {
        const bytes = decodeRecoveryKey(normalizedEntered);
        bytes.fill(0);
        return true;
    } catch {
        return false;
    }
}

async function getOrCreatePendingSignedPreKey(
    userId: string,
    deviceId: string,
    keyId: number
): Promise<SignedPreKeyRecord> {
    const existing = await getSignedPreKey(userId, deviceId, keyId);

    if(existing){
        if (existing.status === 'ACTIVE') {
            throw new SignedPreKeyAlreadyActiveError(keyId);
        }
        if (!existing.privateKey.extractable) {
            throw new Error(
                'Existing pending signed prekey is not exportable and cannot be backed up.',
            );
        }
        return existing;
    }
    let keyPair: CryptoKeyPair;
    try{
        const generated = await crypto.subtle.generateKey(
            { name: 'X25519' },
            true,
            ['deriveKey', 'deriveBits'],
        );
        if (!('publicKey' in generated) || !('privateKey' in generated)) {
            throw new Error('Expected an X25519 key pair.');
        }
        keyPair = generated;
    } catch{
        throw new Error('This browser does not support Web Crypto X25519 keys.');
    }

    const saved = await getOrSavePendingSignedPreKey({
        userId,
        deviceId,
        keyId,
        publicKey: keyPair.publicKey,
        privateKey: keyPair.privateKey,
        status: 'PENDING',
        createdAt: Date.now(),
    });

    if (saved.status === 'ACTIVE') {
        throw new SignedPreKeyAlreadyActiveError(keyId);
    }

    if (!saved.privateKey.extractable) {
        throw new Error(
            'Existing pending signed prekey is not exportable and cannot be backed up.',
        );
    }
    return saved;
}

async function exportSignedPreKeyPublicBase64(publicKey: CryptoKey): Promise<string> {
    let rawBuffer: ArrayBuffer;
    try {
        rawBuffer = await crypto.subtle.exportKey('raw', publicKey);
    } catch {
        throw new Error('Failed to export signed prekey public key.');
    }

    const rawBytes = new Uint8Array(rawBuffer);
    if (rawBytes.byteLength !== X25519_PUBLIC_KEY_BYTE_LENGTH) {
        throw new Error('Unexpected X25519 public key length.');
    }
    return bytesToBase64(rawBytes);
}

async function signSignedPreKey(
    identityRecord: DeviceKeyRecord,
    deviceId: string,
    keyId: number,
    signedPreKeyPublicKey: string
): Promise<string> {
    if (identityRecord.purpose !== 'IDENTITY') {
        throw new Error('Stored device key is not an identity signing key.');
    }

    const message = `winkk:signed-prekey:v1:${deviceId}:${keyId}:${signedPreKeyPublicKey}`;
    const messageBytes = new TextEncoder().encode(message);

    let signatureBuffer: ArrayBuffer;
    try{
        signatureBuffer = await crypto.subtle.sign(
            { name: 'Ed25519' },
            identityRecord.privateKey,
            messageBytes
        );
    } catch {
        throw new Error('Failed to sign the signed prekey with the device identity key.');
    }
    const signatureBytes = new Uint8Array(signatureBuffer);
    if (signatureBytes.byteLength !== ED25519_SIGNATURE_BYTE_LENGTH) {
        throw new Error('Unexpected Ed25519 signature length.');
    }

    const isValid = await crypto.subtle.verify(
        { name: 'Ed25519' },
        identityRecord.publicKey,
        signatureBytes,
        messageBytes,
    );

    if (!isValid) {
        throw new Error('Generated signed prekey signature failed self-verification.');
    }

    return bytesToBase64(signatureBytes);
}

async function encryptDeviceKeyBackup(params: {
    userId: string;
    deviceId: string;
    recoveryKey: string;
    signedPreKeyRecord: SignedPreKeyRecord;
    signedPreKeyPublicKey: string;
}): Promise<{
    encryptedPrivateKeyBackup: string;
    backupNonce: string;
    backupSalt: string;
    backupVersion: 1;
}> {
    const {
        userId,
        deviceId,
        recoveryKey,
        signedPreKeyRecord,
        signedPreKeyPublicKey,
    } = params;

    if (!signedPreKeyRecord.privateKey.extractable) {
        throw new Error('Signed prekey private key is not exportable.');
    }

    let pkcs8Buffer: ArrayBuffer;
    try {
        pkcs8Buffer = await crypto.subtle.exportKey(
            'pkcs8',
            signedPreKeyRecord.privateKey,
        );
    } catch {
        throw new Error('Failed to export signed prekey private key as PKCS#8.');
    }

    const pkcs8Bytes = new Uint8Array(pkcs8Buffer);
    const encoder = new TextEncoder();
    const recoveryKeyBytes = decodeRecoveryKey(recoveryKey);
    const bundle: DeviceKeyBackupBundleV1 = {
        version: BACKUP_VERSION,
        kind: 'winkk-device-key-backup',
        userId,
        deviceId,
        signedPreKey: {
            keyId: signedPreKeyRecord.keyId,
            algorithm: 'X25519',
            purpose: 'SIGNED_PREKEY',
            publicKeyFormat: 'raw',
            publicKey: signedPreKeyPublicKey,
            privateKeyFormat: 'pkcs8',
            privateKey: bytesToBase64(pkcs8Bytes),
        },
        createdAt: signedPreKeyRecord.createdAt,
    };
    const plaintextBytes = encoder.encode(JSON.stringify(bundle));
    const salt = new Uint8Array(new ArrayBuffer(HKDF_SALT_BYTE_LENGTH));
    const nonce = new Uint8Array(new ArrayBuffer(AES_GCM_NONCE_BYTE_LENGTH));
    crypto.getRandomValues(salt);
    crypto.getRandomValues(nonce);

    try{
        const hkdfBaseKey = await crypto.subtle.importKey(
            'raw',
            recoveryKeyBytes,
            { name: 'HKDF' },
            false,
            ['deriveKey'],
        );
        const aesKey = await crypto.subtle.deriveKey(
            {
                name: 'HKDF',
                hash: 'SHA-256',
                salt,
                info: encoder.encode(HKDF_INFO_DEVICE_KEY_BACKUP),
            },
            hkdfBaseKey,
            { name: 'AES-GCM', length: 256 },
            false,
            ['encrypt'],
        );
        const aad = encoder.encode(
            `winkk:device-key-backup:v1:${userId}:${deviceId}`,
        );
        const ciphertextBuffer = await crypto.subtle.encrypt(
            {
                name: 'AES-GCM',
                iv: nonce,
                additionalData: aad,
                tagLength: AES_GCM_TAG_LENGTH_BITS,
            },
            aesKey,
            plaintextBytes,
        );
        const ciphertextBytes = new Uint8Array(ciphertextBuffer);
        if (
            ciphertextBytes.byteLength < MIN_CIPHERTEXT_BYTES ||
            ciphertextBytes.byteLength > MAX_CIPHERTEXT_BYTES
        ) {
            throw new Error('Encrypted backup size is outside the supported range.');
        }
        return {
            encryptedPrivateKeyBackup: bytesToBase64(ciphertextBytes),
            backupNonce: bytesToBase64(nonce),
            backupSalt: bytesToBase64(salt),
            backupVersion: BACKUP_VERSION,
        };
    } catch (err){
        if (
            err instanceof Error &&
            err.message === 'Encrypted backup size is outside the supported range.'
        ) {
            throw err;
        }
        throw new Error(
            'Failed to encrypt device key backup. Ensure your browser supports HKDF-SHA-256 and AES-256-GCM.',
        );
    } finally {
        pkcs8Bytes.fill(0);
        recoveryKeyBytes.fill(0);
        plaintextBytes.fill(0);
    }
}

export async function prepareRecoverySetupRequest(params:{
    userId: string;
    deviceId: string;
    recoveryKey: string;
    keyId?: number;
}): Promise<PreparedRecoverySetupRequest>{
    assertRecoveryCryptoAvailable();

    const keyId = params.keyId ?? INITIAL_SIGNED_PREKEY_ID;
    assertNonEmptyId(params.userId, 'userId');
    assertNonEmptyId(params.deviceId, 'deviceId');
    assertValidKeyId(keyId);

    const identityRecord = await getDeviceKey(
        params.userId,
        params.deviceId,
        'IDENTITY',
    );
    if (!identityRecord) {
        throw new Error(
            'Device identity key not found in IndexedDB for this account.',
        );
    }

    const signedPreKeyRecord = await getOrCreatePendingSignedPreKey(
        params.userId,
        params.deviceId,
        keyId,
    );

    const signedPreKeyPublicKey = await exportSignedPreKeyPublicBase64(
        signedPreKeyRecord.publicKey,
    );

    const signedPreKeySignature = await signSignedPreKey(
        identityRecord,
        params.deviceId,
        keyId,
        signedPreKeyPublicKey,
    );

    const encrypted = await encryptDeviceKeyBackup({
        userId: params.userId,
        deviceId: params.deviceId,
        recoveryKey: params.recoveryKey,
        signedPreKeyRecord,
        signedPreKeyPublicKey,
    });

    return {
        requestId: crypto.randomUUID(),
        signedPreKeyId: keyId,
        payload: {
            signedPreKeyId: keyId,
            signedPreKeyPublicKey,
            signedPreKeySignature,
            ...encrypted,
        },
    };
}