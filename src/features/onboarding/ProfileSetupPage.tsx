import { useEffect, useRef, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { Link, Navigate, useNavigate } from 'react-router';
import { motion } from 'motion/react';
import { ArrowRight, Camera, CheckCircle2, Loader2, Trash2, User } from 'lucide-react';
import { toast } from 'sonner';
import BrandMark from '../../features/home/components/BrandMark';
import { useAccountStore } from '../auth/accountStore.ts';
import { wsClient } from '../../shared/ws/wsClient';
import { uploadProfilePicture } from './profileApi';
import {
    profileSetupFormSchema,
    profileSetupSuccessPayloadSchema,
    validateProfilePictureFile,
    type ProfileSetupFormValues,
    type ProfileSetupPayload,
} from './profileSchemas';

const PENDING_PFP_KEY = 'winkk-profile-picture-key';

export default function ProfileSetupPage() {
    const navigate = useNavigate();
    const userId = useAccountStore((s) => s.userId);
    const setNextStep = useAccountStore((s) => s.setNextStep);

    const fileInputRef = useRef<HTMLInputElement>(null);
    const uploadGenRef = useRef(0);

    const [previewUrl, setPreviewUrl] = useState<string | null>(null);
    const [profilePictureKey, setProfilePictureKey] = useState<string | null>(() =>
        sessionStorage.getItem(PENDING_PFP_KEY),
    );
    const [uploadError, setUploadError] = useState<string | null>(null);
    const [submitError, setSubmitError] = useState<string | null>(null);

    const {
        register,
        handleSubmit,
        watch,
        formState: { errors },
    } = useForm<ProfileSetupFormValues>({
        resolver: zodResolver(profileSetupFormSchema),
        mode: 'onTouched',
        defaultValues: { firstName: '', lastName: '', bio: '' },
    });

    const bioValue = watch('bio') ?? '';

    useEffect(() => {
        void wsClient.connect().catch(() => {
            // Handled gracefully again when the user submits
        });
    }, [userId]);

    useEffect(() => {
        return () => {
            if (previewUrl) URL.revokeObjectURL(previewUrl);
        };
    }, [previewUrl]);

    const uploadMutation = useMutation({
        mutationFn: ({ file }: { file: File; gen: number }) => uploadProfilePicture(file),
        onSuccess: (key, { gen }) => {
            if (gen !== uploadGenRef.current) return;
            setProfilePictureKey(key);
            sessionStorage.setItem(PENDING_PFP_KEY, key);
            setUploadError(null);
            toast.success('Photo uploaded');
        },
        onError: (err, { gen }) => {
            if (gen !== uploadGenRef.current) return;
            setProfilePictureKey(null);
            sessionStorage.removeItem(PENDING_PFP_KEY);
            setUploadError(err instanceof Error ? err.message : 'Could not upload photo.');
        },
    });

    const submitMutation = useMutation({
        mutationFn: async (values: ProfileSetupFormValues) => {
            const bio = values.bio?.trim();
            const payload: ProfileSetupPayload = {
                firstName: values.firstName.trim(),
                lastName: values.lastName.trim(),
                ...(bio ? { bio } : {}),
                ...(profilePictureKey ? { profilePictureKey } : {}),
            };

            const res = await wsClient.sendRequest<ProfileSetupPayload>({
                type: 'PROFILE_SETUP',
                payload,
                successType: 'PROFILE_SETUP_SUCCESS',
                failureType: 'PROFILE_SETUP_FAILED',
            });

            const parsed = profileSetupSuccessPayloadSchema.safeParse(res.payload);
            if (!parsed.success) {
                throw new Error('Unexpected response from server.');
            }

            return parsed.data;
        },
        onSuccess: ({ nextStep }) => {
            sessionStorage.removeItem(PENDING_PFP_KEY);
            setNextStep(nextStep);
            toast.success('Profile saved');

            if (nextStep === 'RECOVERY_SETUP') {
                navigate('/onboarding/recovery-setup', { replace: true });
            } else {
                navigate('/chat', { replace: true });
            }
        },
        onError: (err) => {
            setSubmitError(err instanceof Error ? err.message : 'Unable to process your request.');
        },
    });


    const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        e.target.value = '';
        if (!file) return;

        const validationError = validateProfilePictureFile(file);
        if (validationError) {
            setUploadError(validationError);
            return;
        }

        const gen = uploadGenRef.current + 1;
        uploadGenRef.current = gen;

        setUploadError(null);
        setProfilePictureKey(null);
        sessionStorage.removeItem(PENDING_PFP_KEY);
        setPreviewUrl(URL.createObjectURL(file));

        uploadMutation.mutate({ file, gen });
    };

    const handleRemovePhoto = () => {
        uploadGenRef.current += 1;
        setPreviewUrl(null);
        setProfilePictureKey(null);
        setUploadError(null);
        sessionStorage.removeItem(PENDING_PFP_KEY);
        uploadMutation.reset();
    };

    const onSubmit = (values: ProfileSetupFormValues) => {
        setSubmitError(null);
        submitMutation.mutate(values);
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
            Profile setup
          </span>

                    <h1 className="mt-4 font-display text-2xl font-bold tracking-tight text-foreground">
                        Set up your profile
                    </h1>
                    <p className="mt-1.5 text-sm text-muted">
                        Add your name and an optional photo and bio.
                    </p>

                    <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-6 space-y-4">
                        <div className="flex items-center gap-4">
                            <div className="relative h-20 w-20 shrink-0">
                                {previewUrl ? (
                                    <img
                                        src={previewUrl}
                                        alt="Profile preview"
                                        className="h-20 w-20 rounded-full border border-line object-cover"
                                    />
                                ) : (
                                    <div className="flex h-20 w-20 items-center justify-center rounded-full border border-line bg-sidebar text-muted">
                                        <User size={30} aria-hidden="true" />
                                    </div>
                                )}

                                {uploadMutation.isPending && (
                                    <div className="absolute inset-0 flex items-center justify-center rounded-full bg-canvas/70">
                                        <Loader2 size={20} className="animate-spin text-accent-soft" aria-hidden="true" />
                                    </div>
                                )}
                            </div>

                            <div className="flex flex-col gap-2">
                                <input
                                    ref={fileInputRef}
                                    type="file"
                                    accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp"
                                    className="hidden"
                                    onChange={handleFileChange}
                                />

                                <div className="flex flex-wrap items-center gap-2">
                                    <button
                                        type="button"
                                        onClick={() => fileInputRef.current?.click()}
                                        disabled={submitMutation.isPending}
                                        className="inline-flex items-center gap-1.5 rounded-lg border border-line bg-canvas px-3 py-1.5 text-xs font-medium text-foreground transition-colors hover:bg-sidebar disabled:opacity-60"
                                    >
                                        <Camera size={14} aria-hidden="true" />
                                        {previewUrl || profilePictureKey ? 'Change photo' : 'Upload photo'}
                                    </button>

                                    {(previewUrl || profilePictureKey) && (
                                        <button
                                            type="button"
                                            onClick={handleRemovePhoto}
                                            disabled={submitMutation.isPending}
                                            className="inline-flex items-center gap-1 rounded-lg px-2 py-1.5 text-xs text-muted transition-colors hover:text-danger disabled:opacity-60"
                                        >
                                            <Trash2 size={13} aria-hidden="true" />
                                            Remove
                                        </button>
                                    )}
                                </div>

                                {uploadMutation.isPending ? (
                                    <p className="text-[11px] text-muted">Uploading in background...</p>
                                ) : profilePictureKey && !uploadError ? (
                                    <p className="flex items-center gap-1 text-[11px] text-success">
                                        <CheckCircle2 size={12} aria-hidden="true" />
                                        Photo ready
                                    </p>
                                ) : uploadError ? (
                                    <p role="alert" className="text-[11px] text-danger">
                                        {uploadError}
                                    </p>
                                ) : (
                                    <p className="text-[11px] text-muted">Optional · JPG, PNG, or WebP (max 10 MB)</p>
                                )}
                            </div>
                        </div>

                        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                            <div>
                                <label
                                    htmlFor="firstName"
                                    className="mb-1.5 block text-sm font-medium text-foreground"
                                >
                                    First name
                                </label>
                                <input
                                    id="firstName"
                                    type="text"
                                    maxLength={50}
                                    autoComplete="given-name"
                                    disabled={submitMutation.isPending}
                                    aria-invalid={Boolean(errors.firstName)}
                                    aria-describedby={errors.firstName ? 'firstName-error' : undefined}
                                    className="w-full rounded-xl border border-line bg-canvas px-4 py-2.5 text-sm text-foreground placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                    {...register('firstName')}
                                />
                                {errors.firstName && (
                                    <p id="firstName-error" role="alert" className="mt-1.5 text-xs text-danger">
                                        {errors.firstName.message}
                                    </p>
                                )}
                            </div>

                            <div>
                                <label
                                    htmlFor="lastName"
                                    className="mb-1.5 block text-sm font-medium text-foreground"
                                >
                                    Last name
                                </label>
                                <input
                                    id="lastName"
                                    type="text"
                                    maxLength={50}
                                    autoComplete="family-name"
                                    disabled={submitMutation.isPending}
                                    aria-invalid={Boolean(errors.lastName)}
                                    aria-describedby={errors.lastName ? 'lastName-error' : undefined}
                                    className="w-full rounded-xl border border-line bg-canvas px-4 py-2.5 text-sm text-foreground placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                    {...register('lastName')}
                                />
                                {errors.lastName && (
                                    <p id="lastName-error" role="alert" className="mt-1.5 text-xs text-danger">
                                        {errors.lastName.message}
                                    </p>
                                )}
                            </div>
                        </div>

                        <div>
                            <div className="mb-1.5 flex items-center justify-between">
                                <label htmlFor="bio" className="text-sm font-medium text-foreground">
                                    Bio <span className="font-normal text-muted">(optional)</span>
                                </label>
                                <span className="text-[11px] text-muted">{bioValue.length}/250</span>
                            </div>
                            <textarea
                                id="bio"
                                rows={3}
                                maxLength={250}
                                placeholder="Tell people a bit about yourself"
                                disabled={submitMutation.isPending}
                                aria-invalid={Boolean(errors.bio)}
                                aria-describedby={errors.bio ? 'bio-error' : undefined}
                                className="w-full resize-none rounded-xl border border-line bg-canvas px-4 py-2.5 text-sm text-foreground placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 disabled:opacity-60 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                {...register('bio')}
                            />
                            {errors.bio && (
                                <p id="bio-error" role="alert" className="mt-1.5 text-xs text-danger">
                                    {errors.bio.message}
                                </p>
                            )}
                        </div>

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
                            disabled={submitMutation.isPending || uploadMutation.isPending}
                            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover disabled:opacity-60"
                        >
                            {submitMutation.isPending ? (
                                <>
                                    <Loader2 size={16} className="animate-spin" aria-hidden="true" />
                                    Saving profile...
                                </>
                            ) : uploadMutation.isPending ? (
                                <>
                                    <Loader2 size={16} className="animate-spin" aria-hidden="true" />
                                    Waiting for photo upload...
                                </>
                            ) : (
                                <>
                                    Continue
                                    <ArrowRight size={16} aria-hidden="true" />
                                </>
                            )}
                        </button>
                    </form>
                </motion.div>
            </main>
        </div>
    );
}