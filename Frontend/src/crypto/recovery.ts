import {base64ToBytes, base64UrlToBytes, bytesToBase64, bytesToBase64Url,} from '../shared/utils/encoding.ts';
import {getDeviceKey, getOrSavePendingRecoverySetup, getOrSavePendingSignedPreKey, getPendingRecoverySetup, getSignedPreKey,
    type AccountRecoveryCredentialRequest, type DeviceKeyRecord, type PendingRecoverySetupRecord, type RecoverySetupPayload, type SignedPreKeyRecord,
} from './keyStore.ts';

export type {AccountRecoveryCredentialRequest, PendingRecoverySetupRecord, RecoverySetupPayload,
};

export const INITIAL_SIGNED_PREKEY_ID = 1;
export const BACKUP_VERSION = 1;
export const ACCOUNT_RECOVERY_ENCRYPTION_VERSION = 1;
export const RECOVERY_KEY_BYTE_LENGTH = 32;
export const HKDF_SALT_BYTE_LENGTH = 32;
export const AES_GCM_NONCE_BYTE_LENGTH = 12;
export const ED25519_PUBLIC_KEY_BYTE_LENGTH = 32;
export const X25519_PUBLIC_KEY_BYTE_LENGTH = 32;
export const ED25519_SIGNATURE_BYTE_LENGTH = 64;
export const DEVICE_BACKUP_MIN_CIPHERTEXT_BYTES = 16;
export const DEVICE_BACKUP_MAX_CIPHERTEXT_BYTES = 48 * 1024;
export const ACCOUNT_RECOVERY_MIN_CIPHERTEXT_BYTES = 16;
export const ACCOUNT_RECOVERY_MAX_CIPHERTEXT_BYTES = 3072;

export const HKDF_INFO_DEVICE_KEY_BACKUP = 'winkk:device-key-backup:v1';
export const HKDF_INFO_ACCOUNT_RECOVERY = 'winkk:account-recovery-credential:v1';

const AES_GCM_TAG_LENGTH_BITS = 128;

export function getDeviceKeyBackupAad(userId: string, deviceId: string): string {
    return `${HKDF_INFO_DEVICE_KEY_BACKUP}:${userId}:${deviceId}`;
}

export function getAccountRecoveryAad(userId: string): string {
    return `${HKDF_INFO_ACCOUNT_RECOVERY}:${userId}`;
}

export class SignedPreKeyAlreadyActiveError extends Error {
    constructor(keyId: number) {
        super(`Signed prekey ${keyId} is already active for this device.`);
        this.name = 'SignedPreKeyAlreadyActiveError';
    }
}

export class PendingRecoverySetupMismatchError extends Error {
    constructor() {
        super(
            'This Recovery Key does not match the pending encrypted backup on this device.',
        );
        this.name = 'PendingRecoverySetupMismatchError';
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

export interface PreparedRecoverySetupRequest {
    requestId: string;
    signedPreKeyId: number;
    payload: RecoverySetupPayload;
}

function assertRecoveryCryptoAvailable(): void {
    if (
        (typeof window !== 'undefined' && !window.isSecureContext) ||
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

function randomBytes(length: number): Uint8Array<ArrayBuffer> {
    const bytes = new Uint8Array(new ArrayBuffer(length));
    crypto.getRandomValues(bytes);
    return bytes;
}

async function deriveAesGcmKeyFromRecoveryKey(params: {
    recoveryKeyBytes: Uint8Array<ArrayBuffer>;
    salt: Uint8Array<ArrayBuffer>;
    info: string;
    usage: 'encrypt' | 'decrypt';
}): Promise<CryptoKey> {
    const encoder = new TextEncoder();
    const hkdfBaseKey = await crypto.subtle.importKey(
        'raw',
        params.recoveryKeyBytes,
        { name: 'HKDF' },
        false,
        ['deriveKey'],
    );

    return crypto.subtle.deriveKey(
        {
            name: 'HKDF',
            hash: 'SHA-256',
            salt: params.salt,
            info: encoder.encode(params.info),
        },
        hkdfBaseKey,
        { name: 'AES-GCM', length: 256 },
        false,
        [params.usage],
    );
}

async function encryptWithRecoveryKey(params: {
    recoveryKeyBytes: Uint8Array<ArrayBuffer>;
    plaintext: Uint8Array<ArrayBuffer>;
    info: string;
    aad: string;
    minCiphertextBytes: number;
    maxCiphertextBytes: number;
    errorLabel: string;
}): Promise<{
    ciphertextBase64: string;
    nonceBase64: string;
    saltBase64: string;
}> {
    const salt = randomBytes(HKDF_SALT_BYTE_LENGTH);
    const nonce = randomBytes(AES_GCM_NONCE_BYTE_LENGTH);
    const encoder = new TextEncoder();

    let ciphertextBuffer: ArrayBuffer;
    try {
        const aesKey = await deriveAesGcmKeyFromRecoveryKey({
            recoveryKeyBytes: params.recoveryKeyBytes,
            salt,
            info: params.info,
            usage: 'encrypt',
        });

        ciphertextBuffer = await crypto.subtle.encrypt(
            {
                name: 'AES-GCM',
                iv: nonce,
                additionalData: encoder.encode(params.aad),
                tagLength: AES_GCM_TAG_LENGTH_BITS,
            },
            aesKey,
            params.plaintext,
        );
    } catch {
        throw new Error(
            `Failed to encrypt ${params.errorLabel}. Ensure your browser supports HKDF-SHA-256 and AES-256-GCM.`,
        );
    }

    const ciphertextBytes = new Uint8Array(ciphertextBuffer);
    if (
        ciphertextBytes.byteLength < params.minCiphertextBytes ||
        ciphertextBytes.byteLength > params.maxCiphertextBytes
    ) {
        throw new Error(
            `Encrypted ${params.errorLabel} size is outside the supported range.`,
        );
    }

    return {
        ciphertextBase64: bytesToBase64(ciphertextBytes),
        nonceBase64: bytesToBase64(nonce),
        saltBase64: bytesToBase64(salt),
    };
}

async function decryptWithRecoveryKey(params: {
    recoveryKeyBytes: Uint8Array<ArrayBuffer>;
    ciphertextBase64: string;
    nonceBase64: string;
    saltBase64: string;
    info: string;
    aad: string;
    minCiphertextBytes: number;
    maxCiphertextBytes: number;
    errorLabel: string;
}): Promise<Uint8Array<ArrayBuffer>> {
    const ciphertext = base64ToBytes(params.ciphertextBase64);
    const nonce = base64ToBytes(params.nonceBase64);
    const salt = base64ToBytes(params.saltBase64);

    if (
        ciphertext.byteLength < params.minCiphertextBytes ||
        ciphertext.byteLength > params.maxCiphertextBytes
    ) {
        throw new Error(
            `Encrypted ${params.errorLabel} size is outside the supported range.`,
        );
    }
    if (nonce.byteLength !== AES_GCM_NONCE_BYTE_LENGTH) {
        throw new Error(`Invalid ${params.errorLabel} nonce length.`);
    }
    if (salt.byteLength !== HKDF_SALT_BYTE_LENGTH) {
        throw new Error(`Invalid ${params.errorLabel} salt length.`);
    }

    const aesKey = await deriveAesGcmKeyFromRecoveryKey({
        recoveryKeyBytes: params.recoveryKeyBytes,
        salt,
        info: params.info,
        usage: 'decrypt',
    });

    const plaintextBuffer = await crypto.subtle.decrypt(
        {
            name: 'AES-GCM',
            iv: nonce,
            additionalData: new TextEncoder().encode(params.aad),
            tagLength: AES_GCM_TAG_LENGTH_BITS,
        },
        aesKey,
        ciphertext,
    );

    return new Uint8Array(plaintextBuffer);
}

export function generateRecoveryKey(): string {
    assertRecoveryCryptoAvailable();
    const bytes = randomBytes(RECOVERY_KEY_BYTE_LENGTH);
    try {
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

export function recoveryKeysMatch(expected: string, entered: string): boolean {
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

export async function createAccountRecoveryCredential(params: {
    userId: string;
    recoveryKey: string;
}): Promise<AccountRecoveryCredentialRequest> {
    assertRecoveryCryptoAvailable();
    assertNonEmptyId(params.userId, 'userId');

    let keyPair: CryptoKeyPair;
    try {
        const generated = await crypto.subtle.generateKey(
            { name: 'Ed25519' },
            true,
            ['sign', 'verify'],
        );
        if (!('publicKey' in generated) || !('privateKey' in generated)) {
            throw new Error('Expected an Ed25519 key pair.');
        }
        keyPair = generated;
    } catch {
        throw new Error('This browser does not support Web Crypto Ed25519 keys.');
    }

    let rawPublicBuffer: ArrayBuffer;
    let pkcs8Buffer: ArrayBuffer;
    try {
        rawPublicBuffer = await crypto.subtle.exportKey('raw', keyPair.publicKey);
        pkcs8Buffer = await crypto.subtle.exportKey('pkcs8', keyPair.privateKey);
    } catch {
        throw new Error('Failed to export account recovery Ed25519 key pair.');
    }

    const rawPublicBytes = new Uint8Array(rawPublicBuffer);
    if (rawPublicBytes.byteLength !== ED25519_PUBLIC_KEY_BYTE_LENGTH) {
        throw new Error('Unexpected Ed25519 recovery public key length.');
    }

    const pkcs8Bytes = new Uint8Array(pkcs8Buffer);
    const recoveryKeyBytes = decodeRecoveryKey(params.recoveryKey);

    try {
        const encrypted = await encryptWithRecoveryKey({
            recoveryKeyBytes,
            plaintext: pkcs8Bytes,
            info: HKDF_INFO_ACCOUNT_RECOVERY,
            aad: getAccountRecoveryAad(params.userId),
            minCiphertextBytes: ACCOUNT_RECOVERY_MIN_CIPHERTEXT_BYTES,
            maxCiphertextBytes: ACCOUNT_RECOVERY_MAX_CIPHERTEXT_BYTES,
            errorLabel: 'account recovery credential',
        });

        return {
            recoveryPublicKey: bytesToBase64(rawPublicBytes),
            encryptedPrivateKey: encrypted.ciphertextBase64,
            encryptionNonce: encrypted.nonceBase64,
            encryptionSalt: encrypted.saltBase64,
            encryptionVersion: ACCOUNT_RECOVERY_ENCRYPTION_VERSION,
        };
    } finally {
        pkcs8Bytes.fill(0);
        recoveryKeyBytes.fill(0);
    }
}

/**
 * Decrypts and imports the v1 account recovery Ed25519 private key as non-extractable.
 * Also checks via sign+verify that the decrypted private key matches recoveryPublicKey.
 */
export async function decryptAccountRecoveryPrivateKey(params: {
    userId: string;
    recoveryKey: string;
    credential: AccountRecoveryCredentialRequest;
}): Promise<CryptoKey> {
    assertRecoveryCryptoAvailable();
    assertNonEmptyId(params.userId, 'userId');

    const { credential } = params;
    if (credential.encryptionVersion !== ACCOUNT_RECOVERY_ENCRYPTION_VERSION) {
        throw new Error(
            `Unsupported account recovery encryption version: ${credential.encryptionVersion}.`,
        );
    }

    const publicKeyBytes = base64ToBytes(credential.recoveryPublicKey);
    if (publicKeyBytes.byteLength !== ED25519_PUBLIC_KEY_BYTE_LENGTH) {
        throw new Error('Account recovery public key must decode to 32 bytes.');
    }

    const recoveryKeyBytes = decodeRecoveryKey(params.recoveryKey);
    let pkcs8Bytes: Uint8Array<ArrayBuffer> | null = null;

    try {
        pkcs8Bytes = await decryptWithRecoveryKey({
            recoveryKeyBytes,
            ciphertextBase64: credential.encryptedPrivateKey,
            nonceBase64: credential.encryptionNonce,
            saltBase64: credential.encryptionSalt,
            info: HKDF_INFO_ACCOUNT_RECOVERY,
            aad: getAccountRecoveryAad(params.userId),
            minCiphertextBytes: ACCOUNT_RECOVERY_MIN_CIPHERTEXT_BYTES,
            maxCiphertextBytes: ACCOUNT_RECOVERY_MAX_CIPHERTEXT_BYTES,
            errorLabel: 'account recovery credential',
        });

        const privateKey = await crypto.subtle.importKey(
            'pkcs8',
            pkcs8Bytes,
            { name: 'Ed25519' },
            false,
            ['sign'],
        );

        const publicKey = await crypto.subtle.importKey(
            'raw',
            publicKeyBytes,
            { name: 'Ed25519' },
            false,
            ['verify'],
        );

        const challenge = randomBytes(32);
        const signature = await crypto.subtle.sign(
            { name: 'Ed25519' },
            privateKey,
            challenge,
        );
        const matches = await crypto.subtle.verify(
            { name: 'Ed25519' },
            publicKey,
            signature,
            challenge,
        );
        if (!matches) {
            throw new Error(
                'Decrypted recovery private key does not match the stored public key.',
            );
        }

        return privateKey;
    } finally {
        recoveryKeyBytes.fill(0);
        pkcs8Bytes?.fill(0);
    }
}

export async function decryptDeviceKeyBackupBundle(params: {
    userId: string;
    deviceId: string;
    recoveryKey: string;
    encryptedPrivateKeyBackup: string;
    backupNonce: string;
    backupSalt: string;
    backupVersion: number;
}): Promise<DeviceKeyBackupBundleV1> {
    assertRecoveryCryptoAvailable();
    assertNonEmptyId(params.userId, 'userId');
    assertNonEmptyId(params.deviceId, 'deviceId');

    if (params.backupVersion !== BACKUP_VERSION) {
        throw new Error(`Unsupported device backup version: ${params.backupVersion}.`);
    }

    const recoveryKeyBytes = decodeRecoveryKey(params.recoveryKey);
    let plaintextBytes: Uint8Array<ArrayBuffer> | null = null;

    try {
        plaintextBytes = await decryptWithRecoveryKey({
            recoveryKeyBytes,
            ciphertextBase64: params.encryptedPrivateKeyBackup,
            nonceBase64: params.backupNonce,
            saltBase64: params.backupSalt,
            info: HKDF_INFO_DEVICE_KEY_BACKUP,
            aad: getDeviceKeyBackupAad(params.userId, params.deviceId),
            minCiphertextBytes: DEVICE_BACKUP_MIN_CIPHERTEXT_BYTES,
            maxCiphertextBytes: DEVICE_BACKUP_MAX_CIPHERTEXT_BYTES,
            errorLabel: 'device key backup',
        });

        const parsed = JSON.parse(
            new TextDecoder().decode(plaintextBytes),
        ) as DeviceKeyBackupBundleV1;

        if (
            parsed.version !== BACKUP_VERSION ||
            parsed.kind !== 'winkk-device-key-backup' ||
            parsed.userId !== params.userId ||
            parsed.deviceId !== params.deviceId
        ) {
            throw new Error('Decrypted device backup bundle metadata mismatch.');
        }

        return parsed;
    } finally {
        recoveryKeyBytes.fill(0);
        plaintextBytes?.fill(0);
    }
}

export async function verifyRecoveryKeyAgainstPending(params: {
    userId: string;
    deviceId: string;
    recoveryKey: string;
    payload: RecoverySetupPayload;
}): Promise<void> {
    try {
        await decryptAccountRecoveryPrivateKey({
            userId: params.userId,
            recoveryKey: params.recoveryKey,
            credential: params.payload.accountRecoveryCredential,
        });

        const bundle = await decryptDeviceKeyBackupBundle({
            userId: params.userId,
            deviceId: params.deviceId,
            recoveryKey: params.recoveryKey,
            encryptedPrivateKeyBackup: params.payload.encryptedPrivateKeyBackup,
            backupNonce: params.payload.backupNonce,
            backupSalt: params.payload.backupSalt,
            backupVersion: params.payload.backupVersion,
        });

        if (bundle.signedPreKey.keyId !== params.payload.signedPreKeyId) {
            throw new PendingRecoverySetupMismatchError();
        }
    } catch {
        throw new PendingRecoverySetupMismatchError();
    }
}

async function getOrCreatePendingSignedPreKey(
    userId: string,
    deviceId: string,
    keyId: number,
): Promise<SignedPreKeyRecord> {
    const existing = await getSignedPreKey(userId, deviceId, keyId);

    if (existing) {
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
    try {
        const generated = await crypto.subtle.generateKey(
            { name: 'X25519' },
            true,
            ['deriveKey', 'deriveBits'],
        );
        if (!('publicKey' in generated) || !('privateKey' in generated)) {
            throw new Error('Expected an X25519 key pair.');
        }
        keyPair = generated;
    } catch {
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
    signedPreKeyPublicKey: string,
): Promise<string> {
    if (identityRecord.purpose !== 'IDENTITY') {
        throw new Error('Stored device key is not an identity signing key.');
    }

    const message = `winkk:signed-prekey:v1:${deviceId}:${keyId}:${signedPreKeyPublicKey}`;
    const messageBytes = new TextEncoder().encode(message);

    let signatureBuffer: ArrayBuffer;
    try {
        signatureBuffer = await crypto.subtle.sign(
            { name: 'Ed25519' },
            identityRecord.privateKey,
            messageBytes,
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

    try {
        const encrypted = await encryptWithRecoveryKey({
            recoveryKeyBytes,
            plaintext: plaintextBytes,
            info: HKDF_INFO_DEVICE_KEY_BACKUP,
            aad: getDeviceKeyBackupAad(userId, deviceId),
            minCiphertextBytes: DEVICE_BACKUP_MIN_CIPHERTEXT_BYTES,
            maxCiphertextBytes: DEVICE_BACKUP_MAX_CIPHERTEXT_BYTES,
            errorLabel: 'device key backup',
        });

        return {
            encryptedPrivateKeyBackup: encrypted.ciphertextBase64,
            backupNonce: encrypted.nonceBase64,
            backupSalt: encrypted.saltBase64,
            backupVersion: BACKUP_VERSION,
        };
    } finally {
        pkcs8Bytes.fill(0);
        recoveryKeyBytes.fill(0);
        plaintextBytes.fill(0);
    }
}

export async function prepareRecoverySetupRequest(params: {
    userId: string;
    deviceId: string;
    recoveryKey: string;
    keyId?: number;
}): Promise<PreparedRecoverySetupRequest> {
    assertRecoveryCryptoAvailable();

    const keyId = params.keyId ?? INITIAL_SIGNED_PREKEY_ID;
    assertNonEmptyId(params.userId, 'userId');
    assertNonEmptyId(params.deviceId, 'deviceId');
    assertValidKeyId(keyId);

    // 1. Reuse persisted encrypted pending setup verbatim on reload/retry
    const existingPending = await getPendingRecoverySetup(
        params.userId,
        params.deviceId,
    );
    if (existingPending) {
        await verifyRecoveryKeyAgainstPending({
            userId: params.userId,
            deviceId: params.deviceId,
            recoveryKey: params.recoveryKey,
            payload: existingPending.payload,
        });
        return {
            requestId: existingPending.requestId,
            signedPreKeyId: existingPending.signedPreKeyId,
            payload: existingPending.payload,
        };
    }

    // 2. Load existing non-extractable Ed25519 device identity (never regenerate)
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

    // 3. Reuse existing PENDING X25519 signed prekey or generate + save as PENDING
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

    // 4. Encrypt device-level X25519 backup (device-scoped HKDF info + AAD)
    const encryptedBackup = await encryptDeviceKeyBackup({
        userId: params.userId,
        deviceId: params.deviceId,
        recoveryKey: params.recoveryKey,
        signedPreKeyRecord,
        signedPreKeyPublicKey,
    });

    // 5. Generate & encrypt independent account-level Ed25519 recovery credential
    const accountRecoveryCredential = await createAccountRecoveryCredential({
        userId: params.userId,
        recoveryKey: params.recoveryKey,
    });

    if (accountRecoveryCredential.recoveryPublicKey === identityRecord.identityPublicKey) {
        throw new Error(
            'Account recovery key must be distinct from the device identity key.',
        );
    }
    if (
        accountRecoveryCredential.encryptionSalt === encryptedBackup.backupSalt ||
        accountRecoveryCredential.encryptionNonce === encryptedBackup.backupNonce
    ) {
        throw new Error(
            'Account recovery encryption parameters must be independent from device backup.',
        );
    }

    // 6. Persist encrypted-only payload before sending so retries/reloads stay identical
    const candidate: PendingRecoverySetupRecord = {
        userId: params.userId,
        deviceId: params.deviceId,
        requestId: crypto.randomUUID(),
        signedPreKeyId: keyId,
        payload: {
            signedPreKeyId: keyId,
            signedPreKeyPublicKey,
            signedPreKeySignature,
            ...encryptedBackup,
            accountRecoveryCredential,
        },
        createdAt: Date.now(),
    };

    const saved = await getOrSavePendingRecoverySetup(candidate);
    if (saved.requestId !== candidate.requestId) {
        await verifyRecoveryKeyAgainstPending({
            userId: params.userId,
            deviceId: params.deviceId,
            recoveryKey: params.recoveryKey,
            payload: saved.payload,
        });
    }

    return {
        requestId: saved.requestId,
        signedPreKeyId: saved.signedPreKeyId,
        payload: saved.payload,
    };
}