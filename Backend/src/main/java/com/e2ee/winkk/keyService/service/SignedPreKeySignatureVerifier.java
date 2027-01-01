package com.e2ee.winkk.keyService.service;

import com.e2ee.winkk.common.dto.exception.InvalidDeviceKeyException;
import com.e2ee.winkk.deviceService.entity.Device;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.UUID;

@Component
@Slf4j
public class SignedPreKeySignatureVerifier {
    private static final String SIGNATURE_CONTEXT =
            "winkk:signed-prekey:v1";

    private static final byte[] ED25519_X509_PREFIX = {
            0x30, 0x2A, 0x30, 0x05, 0x06,
            0x03, 0x2B, 0x65, 0x70, 0x03,
            0x21, 0x00
    };

    public void verify(
            Device device,
            Integer keyId,
            String signedPreKeyPublicKeyB64,
            String signatureB64
    ){
        try{
            if(device == null || device.getId() == null || keyId == null || keyId <= 0){
                throw new InvalidDeviceKeyException("Invalid device or key ID");
            }

            byte[] identityPublicKey = Base64.getDecoder().decode(device.getIdentityPublicKey());

            byte[] signedPreKeyPublicKey = Base64.getDecoder().decode(signedPreKeyPublicKeyB64);

            byte[] signatureBytes = Base64.getDecoder().decode(signatureB64);

            if(
                    identityPublicKey.length != 32 ||
                    signedPreKeyPublicKey.length != 32 ||
                    signatureBytes.length != 64){
                throw new InvalidDeviceKeyException("Invalid key or signature length");
            }

            byte[] x590EncodedPublicKey = ByteBuffer.allocate(
                    ED25519_X509_PREFIX.length + identityPublicKey.length
            )
                    .put(ED25519_X509_PREFIX)
                    .put(identityPublicKey)
                    .array();

            var publicKey = KeyFactory.getInstance("Ed25519")
                    .generatePublic(
                            new X509EncodedKeySpec(x590EncodedPublicKey)
                    );

            UUID deviceId = device.getId();

            String signedMessage = SIGNATURE_CONTEXT
                    + ":" + deviceId
                    + ":" + keyId
                    + ":" + signedPreKeyPublicKeyB64;

            Signature verifier = Signature.getInstance("Ed25519");

            verifier.initVerify(publicKey);

            verifier.update(signedMessage.getBytes(StandardCharsets.UTF_8));

            if (!verifier.verify(signatureBytes)) {
                throw new InvalidDeviceKeyException("Invalid signed prekey signature");
            }
        } catch (InvalidDeviceKeyException e){
            throw e;
        } catch (IllegalArgumentException e){
            throw new InvalidDeviceKeyException("Invalid Base64 encoding");
        } catch (GeneralSecurityException e){
            log.debug("Signed prekey verification failed", e);
            throw new InvalidDeviceKeyException("Invalid signed prekey signature");
        }
    }
}
