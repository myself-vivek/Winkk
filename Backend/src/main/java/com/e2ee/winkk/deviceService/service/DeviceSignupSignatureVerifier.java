package com.e2ee.winkk.deviceService.service;

import com.e2ee.winkk.common.dto.exception.InvalidDeviceKeyException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Component
@Slf4j
public class DeviceSignupSignatureVerifier {

    public static final byte[] ED25519_X509_PREFIX = {
            0x30, 0x2A, 0x30, 0x05, 0x06,
            0x03, 0x2B, 0x65, 0x70, 0x03,
            0x21, 0x00
    };

    public void verify(
            String reservationId,
            String authPublicKeyB64,
            String signupSignatureB64
    ){
        try{
            byte[] rawPublicKey = Base64.getDecoder().decode(authPublicKeyB64);

            byte[] rawSignupSignature = Base64.getDecoder().decode(signupSignatureB64);

            if (rawPublicKey.length != 32) {
                throw new InvalidDeviceKeyException("Invalid public key length");
            }

            if (rawSignupSignature.length != 64) {
                throw new InvalidDeviceKeyException("Invalid signature length");
            }

            // Converted raw Ed25519 public key to X.509 encoded key
            byte[] x509EncodedPublicKey =
                    ByteBuffer.allocate(ED25519_X509_PREFIX.length + rawPublicKey.length)
                            .put(ED25519_X509_PREFIX).put(rawPublicKey).array();

            PublicKey publicKey = KeyFactory.getInstance("Ed25519")
                    .generatePublic(new X509EncodedKeySpec(x509EncodedPublicKey));

            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(publicKey);
            verifier.update(("signup-v1:" + reservationId +":"+ authPublicKeyB64)
                    .getBytes(StandardCharsets.UTF_8));

            if(!verifier.verify(rawSignupSignature)){
                throw new InvalidDeviceKeyException("Invalid signature");
            }

        }  catch (InvalidDeviceKeyException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw new InvalidDeviceKeyException("Invalid Base64 encoding");
        } catch (GeneralSecurityException e) {
            log.debug("Device signup signature verification failed", e);
            throw new InvalidDeviceKeyException("Invalid signature");
        }
    }
}
