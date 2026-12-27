import { useState, useRef } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { Link, Navigate, useNavigate } from 'react-router';
import { motion } from 'motion/react';
import { ArrowLeft, ArrowRight, Check, Eye, EyeOff, Loader2, ShieldCheck } from 'lucide-react';
import { toast } from 'sonner';
import BrandMark from "../../home/components/BrandMark.tsx";
import {getOrCreatePendingIdentity, signSignupMessage} from "../../../crypto/identity.ts";
import { promotePendingKeyToDevice } from '../../../crypto/keyStore';
import { getDetectedClientInfo } from '../../../shared/lib/deviceInfo';
import { cn } from '../../../shared/lib/cn';
import { useAccountStore } from '../accountStore';
import { createAccount } from './accountApi';
import {
    PASSWORD_CHECKS,
    signupAccountFormSchema,
    type SignupAccountFormValues,
} from './schemas';
import { useSignupStore } from './signupStore';

export default function SignupAccountPage() {
    const navigate = useNavigate();
    const username = useSignupStore((s) => s.username);
    const reservationId = useSignupStore((s) => s.reservationId);
    const clearSignup = useSignupStore((s) => s.clear);
    const setActiveAccount = useAccountStore((s) => s.setActiveAccount);

    const [showPassword, setShowPassword] = useState(false);
    const [showConfirm, setShowConfirm] = useState(false);
    const [serverError, setServerError] = useState<string | null>(null);
    const didSucceedRef = useRef(false);

    const {
        register,
        handleSubmit,
        watch,
        formState: { errors },
    } = useForm<SignupAccountFormValues>({
        resolver: zodResolver(signupAccountFormSchema),
        mode: 'onTouched',
        defaultValues: { email: '', password: '', confirmPassword: '' },
    });

    const passwordValue = watch('password');

    const createMutation = useMutation({
        mutationFn: async (values: SignupAccountFormValues) => {
            if (!reservationId) {
                throw new Error('Username reservation is missing. Please pick a username first.');
            }

            // Reuse existing pending key pair if present (retries / expired reservations)
            const pendingKey = await getOrCreatePendingIdentity(reservationId);
            const signupSignature = await signSignupMessage(
                pendingKey.identityKeyPair.privateKey,
                reservationId,
                pendingKey.identityPublicKey,
            );
            const client = getDetectedClientInfo();

            // Explicitly omit confirmPassword
            const response = await createAccount({
                reservationId,
                email: values.email,
                password: values.password,
                deviceRequest: {
                    deviceName: client.deviceName,
                    platform: client.platform,
                    identityPublicKey: pendingKey.identityPublicKey,
                    signupSignature,
                },
                sessionInfoRequest: client.sessionInfoRequest,
            });

            const account = response.data;
            if (!account) {
                throw new Error('Server did not return account details.');
            }

            // Atomically migrate pendingKeys -> deviceKeys [userId, deviceId, "IDENTITY"]
            await promotePendingKeyToDevice(reservationId, account.userId, account.deviceId);

            return { account, identityPublicKey: pendingKey.identityPublicKey };
        },
        onSuccess: ({ account, identityPublicKey }) => {
            didSucceedRef.current = true;
            setActiveAccount(account, identityPublicKey);
            clearSignup();
            toast.success('Account created');

            const target =
                account.nextStep === 'PROFILE_SETUP'
                    ? '/onboarding/profile-setup'
                    : account.onboardingCompleted
                        ? '/chat'
                        : '/onboarding/profile-setup';

            navigate(target, { replace: true });
            clearSignup();
        },
        onError: (err) => {
            setServerError(err instanceof Error ? err.message : 'Could not create account.');
        },
    });

    if (!reservationId && !createMutation.isSuccess && !didSucceedRef.current) {
        return <Navigate to="/signup/username" replace />;
    }

    const onSubmit = (values: SignupAccountFormValues) => {
        setServerError(null);
        createMutation.mutate(values);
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
                <Link
                    to="/signup/username"
                    className="inline-flex items-center gap-1.5 text-sm text-muted transition-colors hover:text-foreground"
                >
                    <ArrowLeft size={15} aria-hidden="true" />
                    Change username
                </Link>
            </header>

            <main className="flex flex-1 items-center justify-center px-6 pb-16">
                <motion.div
                    initial={{ opacity: 0, y: 12 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ duration: 0.25 }}
                    className="w-full max-w-md rounded-2xl border border-line bg-elevated p-8 shadow-lg"
                >
                    <div className="flex items-center justify-between gap-3">
            <span className="inline-block rounded-full bg-badge px-2.5 py-0.5 text-xs font-semibold text-badge-fg">
              Step 2
            </span>
                        {username && (
                            <span className="rounded-full border border-line bg-sidebar px-2.5 py-0.5 font-mono text-xs font-medium text-foreground">
                @{username}
              </span>
                        )}
                    </div>

                    <h1 className="mt-4 font-display text-2xl font-bold tracking-tight text-foreground">
                        Create your account
                    </h1>
                    <p className="mt-1.5 text-sm text-muted">
                        Your device identity key is generated locally and never leaves this browser.
                    </p>

                    <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-6 space-y-4">
                        <div>
                            <label htmlFor="email" className="mb-1.5 block text-sm font-medium text-foreground">
                                Email
                            </label>
                            <input
                                id="email"
                                type="email"
                                autoComplete="email"
                                autoFocus
                                placeholder="you@example.com"
                                disabled={createMutation.isPending}
                                aria-invalid={Boolean(errors.email)}
                                aria-describedby={errors.email ? 'email-error' : undefined}
                                className="w-full rounded-xl border border-line bg-canvas px-4 py-2.5 text-sm text-foreground placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                {...register('email')}
                            />
                            {errors.email && (
                                <p id="email-error" role="alert" className="mt-1.5 text-xs text-danger">
                                    {errors.email.message}
                                </p>
                            )}
                        </div>

                        <div>
                            <label
                                htmlFor="password"
                                className="mb-1.5 block text-sm font-medium text-foreground"
                            >
                                Password
                            </label>
                            <div className="relative">
                                <input
                                    id="password"
                                    type={showPassword ? 'text' : 'password'}
                                    autoComplete="new-password"
                                    disabled={createMutation.isPending}
                                    aria-invalid={Boolean(errors.password)}
                                    aria-describedby={errors.password ? 'password-error' : 'password-rules'}
                                    className="w-full rounded-xl border border-line bg-canvas py-2.5 pl-4 pr-10 text-sm text-foreground placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                    {...register('password')}
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowPassword((prev) => !prev)}
                                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                                    className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded-md p-1 text-muted hover:text-foreground"
                                >
                                    {showPassword ? (
                                        <EyeOff size={16} aria-hidden="true" />
                                    ) : (
                                        <Eye size={16} aria-hidden="true" />
                                    )}
                                </button>
                            </div>

                            {errors.password && (
                                <p id="password-error" role="alert" className="mt-1.5 text-xs text-danger">
                                    {errors.password.message}
                                </p>
                            )}

                            <ul
                                id="password-rules"
                                className="mt-2.5 grid grid-cols-1 gap-1 sm:grid-cols-2"
                            >
                                {PASSWORD_CHECKS.map((rule) => {
                                    const passed = rule.test(passwordValue);
                                    return (
                                        <li
                                            key={rule.label}
                                            className={cn(
                                                'flex items-center gap-1.5 text-[11px]',
                                                passed ? 'text-success' : 'text-muted',
                                            )}
                                        >
                                            <Check
                                                size={12}
                                                className={cn(passed ? 'opacity-100' : 'opacity-35')}
                                                aria-hidden="true"
                                            />
                                            {rule.label}
                                        </li>
                                    );
                                })}
                            </ul>
                        </div>

                        <div>
                            <label
                                htmlFor="confirmPassword"
                                className="mb-1.5 block text-sm font-medium text-foreground"
                            >
                                Confirm password
                            </label>
                            <div className="relative">
                                <input
                                    id="confirmPassword"
                                    type={showConfirm ? 'text' : 'password'}
                                    autoComplete="new-password"
                                    disabled={createMutation.isPending}
                                    aria-invalid={Boolean(errors.confirmPassword)}
                                    aria-describedby={errors.confirmPassword ? 'confirm-error' : undefined}
                                    className="w-full rounded-xl border border-line bg-canvas py-2.5 pl-4 pr-10 text-sm text-foreground placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                    {...register('confirmPassword')}
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowConfirm((prev) => !prev)}
                                    aria-label={showConfirm ? 'Hide confirm password' : 'Show confirm password'}
                                    className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded-md p-1 text-muted hover:text-foreground"
                                >
                                    {showConfirm ? (
                                        <EyeOff size={16} aria-hidden="true" />
                                    ) : (
                                        <Eye size={16} aria-hidden="true" />
                                    )}
                                </button>
                            </div>
                            {errors.confirmPassword && (
                                <p id="confirm-error" role="alert" className="mt-1.5 text-xs text-danger">
                                    {errors.confirmPassword.message}
                                </p>
                            )}
                        </div>

                        {serverError && (
                            <p
                                role="alert"
                                className="rounded-xl border border-danger/30 bg-danger/10 px-3.5 py-2.5 text-xs text-danger"
                            >
                                {serverError}
                            </p>
                        )}

                        <button
                            type="submit"
                            disabled={createMutation.isPending}
                            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover disabled:opacity-60"
                        >
                            {createMutation.isPending ? (
                                <>
                                    <Loader2 size={16} className="animate-spin" aria-hidden="true" />
                                    Creating account...
                                </>
                            ) : (
                                <>
                                    Create account
                                    <ArrowRight size={16} aria-hidden="true" />
                                </>
                            )}
                        </button>
                    </form>

                    <p className="mt-5 flex items-center justify-center gap-1.5 text-[11px] text-muted">
                        <ShieldCheck size={13} className="text-accent-soft" aria-hidden="true" />
                        Non-extractable Ed25519 key stored in IndexedDB
                    </p>
                </motion.div>
            </main>
        </div>
    );
}