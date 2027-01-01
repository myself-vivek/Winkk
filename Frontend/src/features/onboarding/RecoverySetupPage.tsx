import { useEffect, useRef, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { Link, Navigate, useNavigate } from 'react-router';
import { motion } from 'motion/react';
import {
    ArrowRight,
    Check,
    Copy,
    Download,
    Eye,
    EyeOff,
    KeyRound,
    Loader2,
    RefreshCw,
    ShieldAlert,
    ShieldCheck,
    Upload,
} from 'lucide-react';
import { toast } from 'sonner';
import BrandMark from '../../features/home/components/BrandMark';
import { useAccountStore } from '../auth/accountStore.ts';
import { wsClient } from '../../shared/ws/wsClient';
import {
    completeRecoverySetup,
    getPendingRecoverySetup,
    type PendingRecoverySetupRecord,
} from '../../crypto/keyStore';
import {
    generateRecoveryKey,
    prepareRecoverySetupRequest,
    recoveryKeysMatch,
    SignedPreKeyAlreadyActiveError,
    verifyRecoveryKeyAgainstPending,
    type PreparedRecoverySetupRequest,
    type RecoverySetupPayload,
} from '../../crypto/recovery';
import {
    downloadRecoveryKeyFile,
    readRecoveryKeyFile,
} from './recoveryKeyFile';
import { recoverySetupSuccessPayloadSchema } from './recoverySchemas';

export default function RecoverySetupPage() {
    const navigate = useNavigate();
    const userId = useAccountStore((s) => s.userId);
    const deviceId = useAccountStore((s) => s.deviceId);
    const nextStep = useAccountStore((s) => s.nextStep);
    const setNextStep = useAccountStore((s) => s.setNextStep);

    const preparedRequestRef = useRef<PreparedRecoverySetupRequest | null>(null);
    const preparedForKeyRef = useRef<string | null>(null);
    const serverSucceededRef = useRef(false);
    const confirmedNextStepRef = useRef<'COMPLETED' | null>(null);
    const submittingRef = useRef(false);
    const copyTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
    const downloadTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
    const fileInputRef = useRef<HTMLInputElement | null>(null);

    const pendingCheckKey =
        userId && deviceId && nextStep !== 'COMPLETED'
            ? `${userId}:${deviceId}`
            : null;
    const [checkedPendingKey, setCheckedPendingKey] = useState<string | null>(null);
    const checkingPending =
        pendingCheckKey !== null && checkedPendingKey !== pendingCheckKey;

    const [pendingRecord, setPendingRecord] =
        useState<PendingRecoverySetupRecord | null>(null);
    const [resumeKey, setResumeKey] = useState('');
    const [resumeFileError, setResumeFileError] = useState<string | null>(null);
    const [serverSucceeded, setServerSucceeded] = useState(false);

    const [recoveryKey, setRecoveryKey] = useState<string | null>(null);
    const [showKey, setShowKey] = useState(true);
    const [copied, setCopied] = useState(false);
    const [downloaded, setDownloaded] = useState(false);
    const [savedConfirmed, setSavedConfirmed] = useState(false);
    const [confirmKey, setConfirmKey] = useState('');
    const [hasPreparedRequest, setHasPreparedRequest] = useState(false);
    const [keyAlreadyActive, setKeyAlreadyActive] = useState(false);
    const [cryptoError, setCryptoError] = useState<string | null>(null);
    const [submitError, setSubmitError] = useState<string | null>(null);

    useEffect(() => {
        if (nextStep === 'COMPLETED') return;
        void wsClient.connect().catch(() => {
            // Handled gracefully again when the user submits
        });
    }, [userId, nextStep]);

    useEffect(() => {
        if (!pendingCheckKey || !userId || !deviceId) return;

        let cancelled = false;

        void getPendingRecoverySetup(userId, deviceId)
            .then((existing) => {
                if (cancelled) return;
                if (existing) {
                    setPendingRecord(existing);
                    preparedRequestRef.current = {
                        requestId: existing.requestId,
                        signedPreKeyId: existing.signedPreKeyId,
                        payload: existing.payload,
                    };
                    setHasPreparedRequest(true);
                } else {
                    setPendingRecord(null);
                    preparedRequestRef.current = null;
                    preparedForKeyRef.current = null;
                    serverSucceededRef.current = false;
                    confirmedNextStepRef.current = null;
                    setServerSucceeded(false);
                    setHasPreparedRequest(false);
                }
            })
            .catch(() => {
                // Fall back to fresh setup check when the user submits
            })
            .finally(() => {
                if (!cancelled) {
                    setCheckedPendingKey(pendingCheckKey);
                }
            });

        return () => {
            cancelled = true;
        };
    }, [pendingCheckKey, userId, deviceId]);

    useEffect(() => {
        return () => {
            if (copyTimerRef.current) {
                clearTimeout(copyTimerRef.current);
                copyTimerRef.current = null;
            }
            if (downloadTimerRef.current) {
                clearTimeout(downloadTimerRef.current);
                downloadTimerRef.current = null;
            }
            preparedRequestRef.current = null;
            preparedForKeyRef.current = null;
            serverSucceededRef.current = false;
            confirmedNextStepRef.current = null;
        };
    }, []);

    const clearTransientSecrets = () => {
        if (copyTimerRef.current) {
            clearTimeout(copyTimerRef.current);
            copyTimerRef.current = null;
        }
        if (downloadTimerRef.current) {
            clearTimeout(downloadTimerRef.current);
            downloadTimerRef.current = null;
        }
        preparedRequestRef.current = null;
        preparedForKeyRef.current = null;
        serverSucceededRef.current = false;
        confirmedNextStepRef.current = null;
        setServerSucceeded(false);
        setPendingRecord(null);
        setResumeKey('');
        setResumeFileError(null);
        setHasPreparedRequest(false);
        setRecoveryKey(null);
        setConfirmKey('');
        setSavedConfirmed(false);
        setCopied(false);
        setDownloaded(false);
        setShowKey(false);
        setSubmitError(null);
        setCryptoError(null);
    };

    const submitMutation = useMutation({
        mutationFn: async (params: {
            currentRecoveryKey: string;
            isResume: boolean;
        }) => {
            if (!userId || !deviceId) {
                throw new Error(
                    'Missing account or device metadata. Please sign in again.',
                );
            }

            if (params.isResume) {
                const pending = preparedRequestRef.current;
                if (!pending) {
                    throw new Error('Pending recovery setup data was not found.');
                }

                if (!serverSucceededRef.current) {
                    await verifyRecoveryKeyAgainstPending({
                        userId,
                        deviceId,
                        recoveryKey: params.currentRecoveryKey,
                        payload: pending.payload,
                    });
                }
            } else if (
                !preparedRequestRef.current ||
                preparedForKeyRef.current !== params.currentRecoveryKey
            ) {
                if (serverSucceededRef.current) {
                    throw new Error(
                        'Recovery setup already succeeded on the server. Please retry.',
                    );
                }

                const prepared = await prepareRecoverySetupRequest({
                    userId,
                    deviceId,
                    recoveryKey: params.currentRecoveryKey,
                });
                preparedRequestRef.current = prepared;
                preparedForKeyRef.current = params.currentRecoveryKey;
                setHasPreparedRequest(true);
            }

            const prepared = preparedRequestRef.current;
            if (!prepared) {
                throw new Error('Unable to prepare recovery setup payload.');
            }

            if (!serverSucceededRef.current) {
                const res = await wsClient.sendRequest<RecoverySetupPayload>({
                    type: 'RECOVERY_SETUP',
                    requestId: prepared.requestId,
                    payload: prepared.payload,
                    successType: 'RECOVERY_SETUP_SUCCESS',
                    failureType: 'RECOVERY_SETUP_FAILED',
                });

                const parsed = recoverySetupSuccessPayloadSchema.safeParse(res.payload);
                if (!parsed.success) {
                    throw new Error('Unexpected response from server.');
                }

                serverSucceededRef.current = true;
                setServerSucceeded(true);
                confirmedNextStepRef.current = parsed.data.nextStep;
            }

            // Atomically flip signedPreKey to ACTIVE and delete pendingRecoverySetup
            await completeRecoverySetup(userId, deviceId, prepared.signedPreKeyId);

            return {
                nextStep: confirmedNextStepRef.current ?? 'COMPLETED',
            };
        },
        onSuccess: ({ nextStep: completedStep }) => {
            clearTransientSecrets();
            setNextStep(completedStep);
            toast.success('Recovery setup complete');
            navigate('/chat', { replace: true });
        },
        onError: (err) => {
            if (err instanceof SignedPreKeyAlreadyActiveError) {
                setKeyAlreadyActive(true);
            }
            setSubmitError(
                err instanceof Error ? err.message : 'Unable to process your request.',
            );
        },
        onSettled: () => {
            submittingRef.current = false;
        },
    });

    if (nextStep === 'COMPLETED') {
        return <Navigate to="/chat" replace />;
    }

    const isMissingMetadata = !userId || !deviceId;
    const hasEnteredConfirmation = confirmKey.trim().length > 0;
    const isConfirmationMatch =
        recoveryKey !== null && recoveryKeysMatch(recoveryKey, confirmKey);
    const canSubmit =
        !isMissingMetadata &&
        !keyAlreadyActive &&
        recoveryKey !== null &&
        savedConfirmed &&
        isConfirmationMatch &&
        !submitMutation.isPending;

    const canSubmitResume =
        !isMissingMetadata &&
        pendingRecord !== null &&
        (serverSucceeded || resumeKey.trim().length > 0) &&
        !submitMutation.isPending;

    const handleGenerateKey = () => {
        if (hasPreparedRequest || submitMutation.isPending) return;
        if (copyTimerRef.current) {
            clearTimeout(copyTimerRef.current);
            copyTimerRef.current = null;
        }
        if (downloadTimerRef.current) {
            clearTimeout(downloadTimerRef.current);
            downloadTimerRef.current = null;
        }
        setCryptoError(null);
        setSubmitError(null);
        setCopied(false);
        setDownloaded(false);
        setSavedConfirmed(false);
        setConfirmKey('');
        setShowKey(true);

        try {
            const generated = generateRecoveryKey();
            setRecoveryKey(generated);
        } catch (err) {
            setCryptoError(
                err instanceof Error
                    ? err.message
                    : 'Your browser does not support secure key generation.',
            );
        }
    };

    const handleCopyKey = async () => {
        if (!recoveryKey) return;
        try {
            await navigator.clipboard.writeText(recoveryKey);
            setCopied(true);
            toast.success('Recovery Key copied');
            if (copyTimerRef.current) clearTimeout(copyTimerRef.current);
            copyTimerRef.current = setTimeout(() => {
                setCopied(false);
                copyTimerRef.current = null;
            }, 2_000);
        } catch {
            toast.error('Could not copy automatically. Select and copy the key manually.');
        }
    };

    const handleDownloadKey = () => {
        if (!recoveryKey) return;
        try {
            downloadRecoveryKeyFile(recoveryKey);
            setDownloaded(true);
            toast.success('Recovery Key file downloaded');
            if (downloadTimerRef.current) clearTimeout(downloadTimerRef.current);
            downloadTimerRef.current = setTimeout(() => {
                setDownloaded(false);
                downloadTimerRef.current = null;
            }, 2_000);
        } catch (err) {
            toast.error(
                err instanceof Error
                    ? err.message
                    : 'Could not download Recovery Key file.',
            );
        }
    };

    const handleImportResumeFile = async (
        e: React.ChangeEvent<HTMLInputElement>,
    ) => {
        const file = e.target.files?.[0];
        e.target.value = '';
        if (!file) return;

        setResumeFileError(null);
        setSubmitError(null);
        try {
            const key = await readRecoveryKeyFile(file);
            setResumeKey(key);
            toast.success('Recovery Key file loaded');
        } catch (err) {
            setResumeFileError(
                err instanceof Error
                    ? err.message
                    : 'Could not read the Recovery Key file.',
            );
        }
    };

    const handleContinue = (e: React.FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        if (!canSubmit || !recoveryKey || submittingRef.current) return;

        submittingRef.current = true;
        setSubmitError(null);
        submitMutation.mutate({
            currentRecoveryKey: recoveryKey,
            isResume: false,
        });
    };

    const handleResumeSubmit = (e: React.FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        if (!canSubmitResume || submittingRef.current) return;

        submittingRef.current = true;
        setSubmitError(null);
        setResumeFileError(null);
        submitMutation.mutate({
            currentRecoveryKey: resumeKey.trim(),
            isResume: true,
        });
    };

    return (
        <div className="flex h-full flex-col overflow-y-auto bg-canvas text-foreground">
            <header className="flex items-center justify-between px-6 py-5">
                <Link
                    to="/"
                    className="rounded-lg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
                >
                    <BrandMark />
                </Link>
            </header>

            <main className="flex flex-1 items-center justify-center px-6 pb-16">
                <motion.div
                    initial={{ opacity: 0, y: 12 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ duration: 0.25 }}
                    className="w-full max-w-md rounded-2xl border border-line bg-elevated p-8 shadow-lg"
                >
                    <span className="inline-block rounded-full bg-badge px-2.5 py-0.5 text-xs font-semibold text-badge-fg">
                        Recovery setup
                    </span>

                    <h1 className="mt-4 font-display text-2xl font-bold tracking-tight text-foreground">
                        {pendingRecord
                            ? 'Finish your pending setup'
                            : 'Secure your conversations'}
                    </h1>
                    <p className="mt-1.5 text-sm text-muted">
                        {pendingRecord
                            ? 'An encrypted Recovery Setup payload is saved on this device waiting for server confirmation. Verify your saved Recovery Key to retry with the exact same keys.'
                            : "Your Recovery Key protects your encrypted device backup and account recovery credential. You'll need it when restoring or authorizing a new device."}
                    </p>

                    {checkingPending ? (
                        <div className="mt-8 flex items-center justify-center gap-2 text-sm text-muted">
                            <Loader2
                                size={16}
                                className="animate-spin"
                                aria-hidden="true"
                            />
                            Checking setup status...
                        </div>
                    ) : isMissingMetadata ? (
                        <div className="mt-6 space-y-4">
                            <p
                                role="alert"
                                className="rounded-xl border border-danger/30 bg-danger/10 px-3.5 py-2.5 text-xs text-danger"
                            >
                                Device metadata is missing for this session. Please sign in
                                again to continue.
                            </p>
                            <Link
                                to="/signup/username"
                                className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                            >
                                Go to sign up
                                <ArrowRight size={16} aria-hidden="true" />
                            </Link>
                        </div>
                    ) : pendingRecord ? (
                        <form
                            onSubmit={handleResumeSubmit}
                            noValidate
                            className="mt-6 space-y-4"
                        >
                            <div className="flex gap-3 rounded-xl border border-line bg-canvas p-3.5">
                                <ShieldCheck
                                    size={18}
                                    className="mt-0.5 shrink-0 text-success"
                                    aria-hidden="true"
                                />
                                <p className="text-xs leading-relaxed text-muted">
                                    To keep your encrypted credentials consistent, retrying
                                    reuses the exact pending payload without generating new
                                    keys, salts, or nonces.
                                </p>
                            </div>

                            {!serverSucceeded && (
                                <div className="space-y-2.5">
                                    <label
                                        htmlFor="resumeRecoveryKey"
                                        className="block text-sm font-medium text-foreground"
                                    >
                                        Enter your saved Recovery Key
                                    </label>
                                    <input
                                        id="resumeRecoveryKey"
                                        type="text"
                                        autoComplete="off"
                                        autoCorrect="off"
                                        autoCapitalize="off"
                                        spellCheck={false}
                                        placeholder="Paste your Recovery Key or import your .key file"
                                        value={resumeKey}
                                        disabled={submitMutation.isPending}
                                        onChange={(e) => {
                                            setResumeKey(e.target.value);
                                            setResumeFileError(null);
                                            setSubmitError(null);
                                        }}
                                        className="w-full rounded-xl border border-line bg-canvas px-4 py-2.5 font-mono text-sm text-foreground placeholder:font-sans placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60"
                                    />

                                    <input
                                        ref={fileInputRef}
                                        type="file"
                                        accept=".key,text/plain"
                                        className="hidden"
                                        onChange={(e) => void handleImportResumeFile(e)}
                                    />

                                    <button
                                        type="button"
                                        disabled={submitMutation.isPending}
                                        onClick={() => fileInputRef.current?.click()}
                                        className="inline-flex w-full items-center justify-center gap-2 rounded-xl border border-line bg-canvas px-4 py-2 text-xs font-semibold text-foreground transition-colors hover:bg-sidebar disabled:opacity-60"
                                    >
                                        <Upload size={14} aria-hidden="true" />
                                        Import Recovery Key (.key)
                                    </button>

                                    {resumeFileError && (
                                        <p
                                            role="alert"
                                            className="text-xs text-danger"
                                        >
                                            {resumeFileError}
                                        </p>
                                    )}
                                </div>
                            )}

                            {submitError && (
                                <p
                                    role="alert"
                                    className="rounded-xl border border-danger/30 bg-danger/10 px-3.5 py-2.5 text-xs text-danger"
                                >
                                    {submitError}
                                </p>
                            )}

                            <button
                                type="submit"
                                disabled={!canSubmitResume}
                                className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover disabled:opacity-60"
                            >
                                {submitMutation.isPending ? (
                                    <>
                                        <Loader2
                                            size={16}
                                            className="animate-spin"
                                            aria-hidden="true"
                                        />
                                        Retrying setup...
                                    </>
                                ) : (
                                    <>
                                        {serverSucceeded
                                            ? 'Finish Setup'
                                            : 'Verify & Retry Setup'}
                                        <ArrowRight size={16} aria-hidden="true" />
                                    </>
                                )}
                            </button>
                        </form>
                    ) : !recoveryKey ? (
                        <div className="mt-6 space-y-4">
                            <div className="flex gap-3 rounded-xl border border-danger/30 bg-danger/10 p-3.5">
                                <ShieldAlert
                                    size={18}
                                    className="mt-0.5 shrink-0 text-danger"
                                    aria-hidden="true"
                                />
                                <p className="text-xs leading-relaxed text-danger">
                                    Your Recovery Key is never sent to Winkk servers. If you
                                    lose it, you will lose access to your encrypted backup and
                                    account recovery credential.
                                </p>
                            </div>

                            {cryptoError && (
                                <p
                                    role="alert"
                                    className="rounded-xl border border-danger/30 bg-danger/10 px-3.5 py-2.5 text-xs text-danger"
                                >
                                    {cryptoError}
                                </p>
                            )}

                            <button
                                type="button"
                                onClick={handleGenerateKey}
                                className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                            >
                                <KeyRound size={16} aria-hidden="true" />
                                Generate Recovery Key
                            </button>
                        </div>
                    ) : (
                        <form onSubmit={handleContinue} noValidate className="mt-6 space-y-5">
                            <div className="space-y-2.5">
                                <div className="flex items-center justify-between">
                                    <span className="text-sm font-medium text-foreground">
                                        Your Recovery Key
                                    </span>
                                    <div className="flex items-center gap-1.5">
                                        <button
                                            type="button"
                                            onClick={() => setShowKey((prev) => !prev)}
                                            className="inline-flex items-center gap-1 rounded-lg border border-line bg-canvas px-2.5 py-1 text-xs font-medium text-foreground transition-colors hover:bg-sidebar"
                                        >
                                            {showKey ? (
                                                <>
                                                    <EyeOff size={13} aria-hidden="true" />
                                                    Hide
                                                </>
                                            ) : (
                                                <>
                                                    <Eye size={13} aria-hidden="true" />
                                                    Show
                                                </>
                                            )}
                                        </button>
                                        <button
                                            type="button"
                                            onClick={() => void handleCopyKey()}
                                            className="inline-flex items-center gap-1 rounded-lg border border-line bg-canvas px-2.5 py-1 text-xs font-medium text-foreground transition-colors hover:bg-sidebar"
                                        >
                                            {copied ? (
                                                <>
                                                    <Check
                                                        size={13}
                                                        className="text-success"
                                                        aria-hidden="true"
                                                    />
                                                    Copied
                                                </>
                                            ) : (
                                                <>
                                                    <Copy size={13} aria-hidden="true" />
                                                    Copy
                                                </>
                                            )}
                                        </button>
                                    </div>
                                </div>

                                <div
                                    aria-label="Generated Recovery Key"
                                    className="rounded-xl border border-line bg-canvas px-4 py-3 font-mono text-sm tracking-wide text-foreground break-all select-all"
                                >
                                    {showKey
                                        ? recoveryKey
                                        : '•••••••••••••••••••••••••••••••••••••••••••'}
                                </div>

                                <button
                                    type="button"
                                    onClick={handleDownloadKey}
                                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl border border-line bg-canvas px-4 py-2 text-xs font-semibold text-foreground transition-colors hover:bg-sidebar"
                                >
                                    {downloaded ? (
                                        <>
                                            <Check
                                                size={14}
                                                className="text-success"
                                                aria-hidden="true"
                                            />
                                            Downloaded .key file
                                        </>
                                    ) : (
                                        <>
                                            <Download size={14} aria-hidden="true" />
                                            Download Recovery Key (.key)
                                        </>
                                    )}
                                </button>

                                {!hasPreparedRequest && !submitMutation.isPending && (
                                    <button
                                        type="button"
                                        onClick={handleGenerateKey}
                                        className="inline-flex items-center gap-1.5 text-xs text-muted transition-colors hover:text-foreground"
                                    >
                                        <RefreshCw size={12} aria-hidden="true" />
                                        Generate a different key
                                    </button>
                                )}
                            </div>

                            <div className="flex gap-3 rounded-xl border border-danger/30 bg-danger/10 p-3.5">
                                <ShieldAlert
                                    size={18}
                                    className="mt-0.5 shrink-0 text-danger"
                                    aria-hidden="true"
                                />
                                <p className="text-xs leading-relaxed text-danger">
                                    Store this .key file in a password manager or offline safe.
                                    Losing it means permanently losing access to your encrypted
                                    backup and account recovery credential. It will not be shown
                                    again after setup completes.
                                </p>
                            </div>

                            <label className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-line bg-canvas px-3.5 py-3 text-xs leading-relaxed text-foreground">
                                <input
                                    type="checkbox"
                                    checked={savedConfirmed}
                                    disabled={submitMutation.isPending}
                                    onChange={(e) => setSavedConfirmed(e.target.checked)}
                                    className="mt-0.5 h-4 w-4 shrink-0 rounded border-line accent-accent disabled:opacity-60"
                                />
                                <span>
                                    I have saved my Recovery Key somewhere safe and understand
                                    that losing it means losing access to my encrypted backup
                                    and account recovery credential.
                                </span>
                            </label>

                            <div>
                                <label
                                    htmlFor="confirmRecoveryKey"
                                    className="mb-1.5 block text-sm font-medium text-foreground"
                                >
                                    Re-enter Recovery Key
                                </label>
                                <input
                                    id="confirmRecoveryKey"
                                    type="text"
                                    autoComplete="off"
                                    autoCorrect="off"
                                    autoCapitalize="off"
                                    spellCheck={false}
                                    placeholder="Paste or type your Recovery Key to verify"
                                    value={confirmKey}
                                    disabled={submitMutation.isPending || hasPreparedRequest}
                                    onChange={(e) => setConfirmKey(e.target.value)}
                                    aria-invalid={hasEnteredConfirmation && !isConfirmationMatch}
                                    aria-describedby={
                                        hasEnteredConfirmation ? 'confirm-key-status' : undefined
                                    }
                                    className="w-full rounded-xl border border-line bg-canvas px-4 py-2.5 font-mono text-sm text-foreground placeholder:font-sans placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                />
                                {hasEnteredConfirmation &&
                                    (isConfirmationMatch ? (
                                        <p
                                            id="confirm-key-status"
                                            className="mt-1.5 flex items-center gap-1 text-xs text-success"
                                        >
                                            <ShieldCheck size={13} aria-hidden="true" />
                                            Recovery Key verified
                                        </p>
                                    ) : (
                                        <p
                                            id="confirm-key-status"
                                            role="alert"
                                            className="mt-1.5 text-xs text-danger"
                                        >
                                            That does not match your Recovery Key. Check for
                                            missing or extra characters.
                                        </p>
                                    ))}
                            </div>

                            {submitError && (
                                <div
                                    role="alert"
                                    className="space-y-1 rounded-xl border border-danger/30 bg-danger/10 px-3.5 py-2.5 text-xs text-danger"
                                >
                                    <p>{submitError}</p>
                                    {hasPreparedRequest && !keyAlreadyActive && (
                                        <p className="text-danger/80">
                                            Retrying will reuse the exact same Recovery Key,
                                            device backup, and account recovery credential.
                                        </p>
                                    )}
                                </div>
                            )}

                            {keyAlreadyActive ? (
                                <Link
                                    to="/chat"
                                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                                >
                                    Continue to chat
                                    <ArrowRight size={16} aria-hidden="true" />
                                </Link>
                            ) : (
                                <button
                                    type="submit"
                                    disabled={!canSubmit}
                                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover disabled:opacity-60"
                                >
                                    {submitMutation.isPending ? (
                                        <>
                                            <Loader2
                                                size={16}
                                                className="animate-spin"
                                                aria-hidden="true"
                                            />
                                            Securing backup...
                                        </>
                                    ) : (
                                        <>
                                            {hasPreparedRequest
                                                ? serverSucceeded
                                                    ? 'Finish Setup'
                                                    : 'Retry Recovery Setup'
                                                : 'Continue'}
                                            <ArrowRight size={16} aria-hidden="true" />
                                        </>
                                    )}
                                </button>
                            )}
                        </form>
                    )}
                </motion.div>
            </main>
        </div>
    );
}