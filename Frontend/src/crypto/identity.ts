import {
    getLatestPendingKey,
    getPendingKeyByReservation,
    savePendingKey,
    type PendingIdentityKeyRecord
} from "./keyStore.ts";

import {bytesToBase64} from "../shared/utils/encoding.ts";

function assertWebCryptoAvailable(){
    if(!window.isSecureContext || !globalThis.crypto?.subtle){
        throw new Error('Web Crypto API requires HTTPS or localhost.');
    }
}

export async function getOrCreatePendingIdentity(
    reservationId: string,
): Promise<PendingIdentityKeyRecord>{
    assertWebCryptoAvailable();

    const existing = await getPendingKeyByReservation(reservationId);
    if(existing){
        return existing;
    }

    const reusable = await getLatestPendingKey();
    if(reusable){
        const rebound: PendingIdentityKeyRecord = {
            reservationId,
            identityPublicKey: reusable.identityPublicKey,
            identityKeyPair: reusable.identityKeyPair,
            createdAt: reusable.createdAt,
        };
        await savePendingKey(rebound, reusable.reservationId);
        return rebound;
    }

    let keyPair: CryptoKeyPair;
    try{
        const generated =
            await crypto.subtle.generateKey({name: 'Ed25519'}, false,['sign','verify'])

        if (!('publicKey' in generated) || !('privateKey' in generated)) {
            throw new Error('Expected an Ed25519 key pair.');
        }

        keyPair = generated;
    } catch{
        throw new Error('This browser does not support Web Crypto Ed25519 keys.');
    }

    const rawPublicKey = await crypto.subtle.exportKey('raw', keyPair.publicKey);
    const identityPublicKey = bytesToBase64(new Uint8Array(rawPublicKey));

    const record: PendingIdentityKeyRecord = {
        reservationId,
        identityPublicKey,
        identityKeyPair: {
            publicKey: keyPair.publicKey,
            privateKey: keyPair.privateKey
        },
        createdAt: Date.now()
    };

    await savePendingKey(record);
    return record;
}

export async function signSignupMessage(
    privateKey: CryptoKey,
    reservationId: string,
    identityPublicKey: string
): Promise<string> {
    assertWebCryptoAvailable();

    const message = `signup-v1:${reservationId}:${identityPublicKey}`
    const messageBytes = new TextEncoder().encode(message);
    const signatureBuffer = await crypto.subtle.sign({ name: 'Ed25519' }, privateKey, messageBytes);

    return bytesToBase64(new Uint8Array(signatureBuffer));
}