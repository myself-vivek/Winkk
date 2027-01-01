import { openDB, type DBSchema, type IDBPDatabase } from 'idb';

export const KEY_DB_NAME = 'winkk-keys';
export const KEY_DB_VERSION = 3;

export type KeyPurpose = 'IDENTITY';
export type SignedPreKeyStatus = 'PENDING' | 'ACTIVE';

export interface AccountRecoveryCredentialRequest {
    recoveryPublicKey: string;
    encryptedPrivateKey: string;
    encryptionNonce: string;
    encryptionSalt: string;
    encryptionVersion: 1;
}

export interface RecoverySetupPayload {
    signedPreKeyId: number;
    signedPreKeyPublicKey: string;
    signedPreKeySignature: string;
    encryptedPrivateKeyBackup: string;
    backupNonce: string;
    backupSalt: string;
    backupVersion: 1;
    accountRecoveryCredential: AccountRecoveryCredentialRequest;
}

export interface PendingRecoverySetupRecord {
    userId: string;
    deviceId: string;
    requestId: string;
    signedPreKeyId: number;
    payload: RecoverySetupPayload;
    createdAt: number;
}

export interface PendingIdentityKeyRecord {
    reservationId: string;
    identityPublicKey: string;
    identityKeyPair: {
        publicKey: CryptoKey;
        privateKey: CryptoKey;
    };
    createdAt: number;
}

export interface DeviceKeyRecord {
    userId: string;
    deviceId: string;
    purpose: KeyPurpose;
    identityPublicKey: string;
    publicKey: CryptoKey;
    privateKey: CryptoKey;
    version: 1;
    createdAt: number;
}

export interface SignedPreKeyRecord {
    userId: string;
    deviceId: string;
    keyId: number;
    publicKey: CryptoKey;
    privateKey: CryptoKey;
    status: SignedPreKeyStatus;
    createdAt: number;
}

interface WinkkKeyDb extends DBSchema {
    pendingKeys: {
        key: string;
        value: PendingIdentityKeyRecord;
    };
    deviceKeys: {
        key: [string, string, KeyPurpose];
        value: DeviceKeyRecord;
    };
    signedPreKeys: {
        key: [string, string, number];
        value: SignedPreKeyRecord;
    };
    pendingRecoverySetup: {
        key: [string, string];
        value: PendingRecoverySetupRecord;
    };
}

let dbPromise: Promise<IDBPDatabase<WinkkKeyDb>> | null = null;

function getKeyDB(): Promise<IDBPDatabase<WinkkKeyDb>> {
    if (!dbPromise) {
        dbPromise = openDB<WinkkKeyDb>(KEY_DB_NAME, KEY_DB_VERSION, {
            upgrade(db) {
                if (!db.objectStoreNames.contains('pendingKeys')) {
                    db.createObjectStore('pendingKeys', { keyPath: 'reservationId' });
                }
                if (!db.objectStoreNames.contains('deviceKeys')) {
                    db.createObjectStore('deviceKeys', {
                        keyPath: ['userId', 'deviceId', 'purpose'],
                    });
                }
                if (!db.objectStoreNames.contains('signedPreKeys')) {
                    db.createObjectStore('signedPreKeys', {
                        keyPath: ['userId', 'deviceId', 'keyId'],
                    });
                }
                if (!db.objectStoreNames.contains('pendingRecoverySetup')) {
                    db.createObjectStore('pendingRecoverySetup', {
                        keyPath: ['userId', 'deviceId'],
                    });
                }
            },
        });
    }
    return dbPromise;
}

export async function getPendingKeyByReservation(
    reservationId: string,
): Promise<PendingIdentityKeyRecord | undefined> {
    const db = await getKeyDB();
    return db.get('pendingKeys', reservationId);
}

export async function getLatestPendingKey(): Promise<PendingIdentityKeyRecord | undefined> {
    const db = await getKeyDB();
    const all = await db.getAll('pendingKeys');
    return all.sort((a, b) => b.createdAt - a.createdAt)[0];
}

export async function savePendingKey(
    record: PendingIdentityKeyRecord,
    replaceReservationId?: string,
): Promise<void> {
    const db = await getKeyDB();
    const tx = db.transaction('pendingKeys', 'readwrite');
    await tx.store.put(record);
    if (replaceReservationId && replaceReservationId !== record.reservationId) {
        await tx.store.delete(replaceReservationId);
    }
    await tx.done;
}

export async function promotePendingKeyToDevice(
    reservationId: string,
    userId: string,
    deviceId: string,
): Promise<DeviceKeyRecord> {
    const db = await getKeyDB();
    const tx = db.transaction(['pendingKeys', 'deviceKeys'], 'readwrite');
    const pendingStore = tx.objectStore('pendingKeys');
    const deviceStore = tx.objectStore('deviceKeys');

    const pending = await pendingStore.get(reservationId);
    if (!pending) {
        throw new Error('Pending identity key not found for this reservation.');
    }

    const deviceRecord: DeviceKeyRecord = {
        userId,
        deviceId,
        purpose: 'IDENTITY',
        identityPublicKey: pending.identityPublicKey,
        publicKey: pending.identityKeyPair.publicKey,
        privateKey: pending.identityKeyPair.privateKey,
        version: 1,
        createdAt: pending.createdAt,
    };

    await deviceStore.put(deviceRecord);
    await pendingStore.delete(reservationId);
    await tx.done;

    return deviceRecord;
}

export async function getDeviceKey(
    userId: string,
    deviceId: string,
    purpose: KeyPurpose = 'IDENTITY',
): Promise<DeviceKeyRecord | undefined> {
    const db = await getKeyDB();
    return db.get('deviceKeys', [userId, deviceId, purpose]);
}

export async function getSignedPreKey(
    userId: string,
    deviceId: string,
    keyId: number,
): Promise<SignedPreKeyRecord | undefined> {
    const db = await getKeyDB();
    return db.get('signedPreKeys', [userId, deviceId, keyId]);
}

export async function getOrSavePendingSignedPreKey(
    candidate: SignedPreKeyRecord,
): Promise<SignedPreKeyRecord> {
    const db = await getKeyDB();
    const tx = db.transaction('signedPreKeys', 'readwrite');

    const existing = await tx.store.get([
        candidate.userId,
        candidate.deviceId,
        candidate.keyId,
    ]);

    if (existing) {
        await tx.done;
        return existing;
    }
    await tx.store.put(candidate);
    await tx.done;
    return candidate;
}

export async function markSignedPreKeyActive(
    userId: string,
    deviceId: string,
    keyId: number,
): Promise<SignedPreKeyRecord> {
    const db = await getKeyDB();
    const tx = db.transaction('signedPreKeys', 'readwrite');
    const existing = await tx.store.get([userId, deviceId, keyId]);
    if (!existing) {
        tx.abort();
        throw new Error(`Signed prekey ${keyId} not found in IndexedDB.`);
    }

    const updated: SignedPreKeyRecord = {
        ...existing,
        status: 'ACTIVE',
    };
    await tx.store.put(updated);
    await tx.done;
    return updated;
}

export async function getPendingRecoverySetup(
    userId: string,
    deviceId: string,
): Promise<PendingRecoverySetupRecord | undefined> {
    const db = await getKeyDB();
    return db.get('pendingRecoverySetup', [userId, deviceId]);
}

export async function getOrSavePendingRecoverySetup(
    candidate: PendingRecoverySetupRecord,
): Promise<PendingRecoverySetupRecord> {
    const db = await getKeyDB();
    const tx = db.transaction('pendingRecoverySetup', 'readwrite');
    const existing = await tx.store.get([candidate.userId, candidate.deviceId]);
    if (existing) {
        await tx.done;
        return existing;
    }
    await tx.store.put(candidate);
    await tx.done;
    return candidate;
}

export async function completeRecoverySetup(
    userId: string,
    deviceId: string,
    keyId: number,
): Promise<SignedPreKeyRecord> {
    const db = await getKeyDB();
    const tx = db.transaction(
        ['signedPreKeys', 'pendingRecoverySetup'],
        'readwrite',
    );
    const signedPreKeyStore = tx.objectStore('signedPreKeys');
    const pendingSetupStore = tx.objectStore('pendingRecoverySetup');

    const existing = await signedPreKeyStore.get([userId, deviceId, keyId]);
    if (!existing) {
        tx.abort();
        throw new Error(`Signed prekey ${keyId} not found in IndexedDB.`);
    }

    const updated: SignedPreKeyRecord = {
        ...existing,
        status: 'ACTIVE',
    };

    await signedPreKeyStore.put(updated);
    await pendingSetupStore.delete([userId, deviceId]);
    await tx.done;

    return updated;
}