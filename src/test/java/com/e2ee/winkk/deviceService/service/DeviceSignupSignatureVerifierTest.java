package com.e2ee.winkk.deviceService.service;

import com.e2ee.winkk.common.dto.exception.InvalidDeviceKeyException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Arrays;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class DeviceSignupSignatureVerifierTest {

    private final DeviceSignupSignatureVerifier verifier =
            new DeviceSignupSignatureVerifier();

    @Test
    void verify_shouldPass_whenSignatureIsValid() throws Exception{

        String reservationId = "reservation-123";

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("Ed25519");

        KeyPair keyPair = generator.generateKeyPair();

        byte[] encodedPublicKey = keyPair.getPublic().getEncoded();

        byte[] rawPublicKey = Arrays.copyOfRange(
                encodedPublicKey,
                encodedPublicKey.length - 32,
                encodedPublicKey.length
        );

        String publicKeyB64 = Base64.getEncoder()
                .encodeToString(rawPublicKey);

        String message = "signup-v1:"
                + reservationId
                + ":"
                + publicKeyB64;

        Signature signer = Signature.getInstance("Ed25519");

        signer.initSign(keyPair.getPrivate());

        signer.update(message.getBytes(StandardCharsets.UTF_8));

        byte[] signatureBytes = signer.sign();

        String signatureB64 = Base64.getEncoder()
                .encodeToString(signatureBytes);

        assertDoesNotThrow(() ->
                verifier.verify(
                        reservationId,
                        publicKeyB64,
                        signatureB64
                )
        );
    }

    @Test
    void verify_shouldThrowException_whenSignatureIsInvalid() throws Exception {


        String reservationId = "reservation-123";

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("Ed25519");

        KeyPair keyPair = generator.generateKeyPair();

        byte[] encodedPublicKey = keyPair.getPublic().getEncoded();

        byte[] rawPublicKey = Arrays.copyOfRange(
                encodedPublicKey,
                encodedPublicKey.length - 32,
                encodedPublicKey.length
        );

        String publicKeyB64 = Base64.getEncoder()
                .encodeToString(rawPublicKey);

        String message = "signup-v1:"
                + reservationId
                + ":"
                + publicKeyB64;

        Signature signer = Signature.getInstance("Ed25519");

        signer.initSign(keyPair.getPrivate());

        signer.update(message.getBytes(StandardCharsets.UTF_8));

        byte[] signatureBytes = signer.sign();


        signatureBytes[0] ^= 1;

        String invalidSignatureB64 = Base64.getEncoder()
                .encodeToString(signatureBytes);


        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        reservationId,
                        publicKeyB64,
                        invalidSignatureB64
                )
        );


        assertEquals("Invalid signature", exception.getMessage());
    }

    @Test
    void verify_shouldThrowException_whenReservationIdIsModified() throws Exception {


        String originalReservationId = "reservation-123";
        String modifiedReservationId = "reservation-456";

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("Ed25519");

        KeyPair keyPair = generator.generateKeyPair();

        byte[] encodedPublicKey = keyPair.getPublic().getEncoded();

        byte[] rawPublicKey = Arrays.copyOfRange(
                encodedPublicKey,
                encodedPublicKey.length - 32,
                encodedPublicKey.length
        );

        String publicKeyB64 = Base64.getEncoder()
                .encodeToString(rawPublicKey);

        String message = "signup-v1:"
                + originalReservationId
                + ":"
                + publicKeyB64;

        Signature signer = Signature.getInstance("Ed25519");

        signer.initSign(keyPair.getPrivate());
        signer.update(message.getBytes(StandardCharsets.UTF_8));

        String signatureB64 = Base64.getEncoder()
                .encodeToString(signer.sign());


        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        modifiedReservationId,
                        publicKeyB64,
                        signatureB64
                )
        );


        assertEquals("Invalid signature", exception.getMessage());
    }

    @Test
    void verify_shouldThrowException_whenPublicKeyHasInvalidBase64() {


        String reservationId = "reservation-123";

        String invalidPublicKey = "INVALID_BASE64_%%%";
        String signature = Base64.getEncoder()
                .encodeToString(new byte[64]);


        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        reservationId,
                        invalidPublicKey,
                        signature
                )
        );


        assertEquals("Invalid Base64 encoding", exception.getMessage());
    }

    @Test
    void verify_shouldThrowException_whenPublicKeyLengthIsInvalid() {


        String reservationId = "reservation-123";

        String invalidPublicKey = Base64.getEncoder()
                .encodeToString(new byte[31]);

        String validLengthSignature = Base64.getEncoder()
                .encodeToString(new byte[64]);


        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        reservationId,
                        invalidPublicKey,
                        validLengthSignature
                )
        );


        assertEquals(
                "Invalid public key length",
                exception.getMessage()
        );
    }

    @Test
    void verify_shouldThrowException_whenSignatureLengthIsInvalid() {


        String reservationId = "reservation-123";

        String validPublicKey = Base64.getEncoder()
                .encodeToString(new byte[32]);

        String invalidSignature = Base64.getEncoder()
                .encodeToString(new byte[63]);


        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        reservationId,
                        validPublicKey,
                        invalidSignature
                )
        );

        assertEquals(
                "Invalid signature length",
                exception.getMessage()
        );
    }

    @Test
    void verify_shouldThrowException_whenSignatureHasInvalidBase64() {

        String reservationId = "reservation-123";

        String validLengthPublicKey = Base64.getEncoder()
                .encodeToString(new byte[32]);

        String invalidSignature = "INVALID_BASE64_%%%";

        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        reservationId,
                        validLengthPublicKey,
                        invalidSignature
                )
        );

        assertEquals(
                "Invalid Base64 encoding",
                exception.getMessage()
        );
    }

    @Test
    void verify_shouldThrowException_whenSignatureBelongsToDifferentIdentityKey()
            throws Exception {

        String reservationId = "reservation-123";

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("Ed25519");

        KeyPair originalKeyPair = generator.generateKeyPair();
        KeyPair anotherKeyPair = generator.generateKeyPair();

        byte[] originalPublicKey = Arrays.copyOfRange(
                originalKeyPair.getPublic().getEncoded(),
                originalKeyPair.getPublic().getEncoded().length - 32,
                originalKeyPair.getPublic().getEncoded().length
        );

        String originalPublicKeyB64 = Base64.getEncoder()
                .encodeToString(originalPublicKey);

        String message = "signup-v1:"
                + reservationId
                + ":"
                + originalPublicKeyB64;

        // Sign using the WRONG identity private key.
        Signature signer = Signature.getInstance("Ed25519");

        signer.initSign(anotherKeyPair.getPrivate());

        signer.update(message.getBytes(StandardCharsets.UTF_8));

        String signatureB64 = Base64.getEncoder()
                .encodeToString(signer.sign());

        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        reservationId,
                        originalPublicKeyB64,
                        signatureB64
                )
        );

        assertEquals("Invalid signature", exception.getMessage());
    }

    @Test
    void verify_shouldThrowException_whenPublicKeyEncodingIsInvalid() {

        String reservationId = "reservation-123";

        // 32 bytes, but invalid Ed25519 point encoding.
        byte[] invalidPublicKey = new byte[32];
        Arrays.fill(invalidPublicKey, (byte) 0xFF);

        String publicKeyB64 = Base64.getEncoder()
                .encodeToString(invalidPublicKey);

        String signatureB64 = Base64.getEncoder()
                .encodeToString(new byte[64]);

        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> verifier.verify(
                        reservationId,
                        publicKeyB64,
                        signatureB64
                )
        );

        assertEquals("Invalid signature", exception.getMessage());
    }
}