import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { Link } from 'react-router';
import { AnimatePresence, motion } from 'motion/react';
import { ArrowLeft, ArrowRight, CheckCircle2, Loader2, Pencil } from 'lucide-react';
import { toast } from 'sonner';
import BrandMark from "../../home/components/BrandMark.tsx";
import { checkUsername } from './accountApi.ts'
import { usernameFormSchema, type UsernameFormValues } from './schemas';
import { useSignupStore } from './signupStore';
import {useNavigate} from 'react-router'

export default function SignupUsernamePage() {
    const savedUsername = useSignupStore((s) => s.username);
    const reservationId = useSignupStore((s) => s.reservationId);
    const setReservation = useSignupStore((s) => s.setReservation);
    const navigate = useNavigate();
    const clear = useSignupStore((s) => s.clear);

    const {
        register,
        handleSubmit,
        reset,
        setError,
        formState: { errors },
    } = useForm<UsernameFormValues>({
        resolver: zodResolver(usernameFormSchema),
        defaultValues: { username: savedUsername },
    });

    const checkMutation = useMutation({
        mutationFn: (username: string) => checkUsername(username),
        onSuccess: (res, username) => {
            if (res.data?.result && res.data.reservationId) {
                setReservation(username, res.data.reservationId);
                return;
            }

            setError('username', {
                type: 'server',
                message: 'That username is already taken.',
            });
        },
        onError: (err) => {
            setError('username', {
                type: 'server',
                message: err instanceof Error ? err.message : 'Could not check username',
            });
        },
    });

    const usernameField = register('username');

    const onSubmit = ({ username }: UsernameFormValues) => {
        checkMutation.mutate(username);
    };

    const handleContinue = () => {
        navigate('/signup');
        toast.info(`Continuing as @${savedUsername}`);
    };

    const handleChangeUsername = () => {
        reset({ username: savedUsername });
        clear();
        checkMutation.reset();
    };

    const isReserved = Boolean(reservationId && savedUsername);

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
                    to="/"
                    className="inline-flex items-center gap-1.5 text-sm text-muted transition-colors hover:text-foreground"
                >
                    <ArrowLeft size={15} aria-hidden="true" />
                    Back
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
            Step 1
          </span>

                    <AnimatePresence mode="wait">
                        {isReserved ? (
                            <motion.div
                                key="reserved"
                                initial={{ opacity: 0, y: 8 }}
                                animate={{ opacity: 1, y: 0 }}
                                exit={{ opacity: 0, y: -8 }}
                                transition={{ duration: 0.18 }}
                                className="mt-4"
                            >
                                <div className="flex items-center gap-2 text-success">
                                    <CheckCircle2 size={20} aria-hidden="true" />
                                    <span className="text-sm font-semibold">Username available</span>
                                </div>

                                <h1 className="mt-3 font-display text-2xl font-bold tracking-tight text-foreground">
                                    Claim <span className="font-mono">@{savedUsername}</span>?
                                </h1>
                                <p className="mt-1.5 text-sm text-muted">
                                    This handle is reserved for you. Continue to finish creating your account.
                                </p>

                                <button
                                    type="button"
                                    onClick={handleContinue}
                                    className="mt-6 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                                >
                                    Continue to sign up
                                    <ArrowRight size={16} aria-hidden="true" />
                                </button>

                                <button
                                    type="button"
                                    onClick={handleChangeUsername}
                                    className="mt-3 inline-flex w-full items-center justify-center gap-1.5 rounded-lg py-1.5 text-xs font-medium text-muted transition-colors hover:text-foreground"
                                >
                                    <Pencil size={12} aria-hidden="true" />
                                    Change username
                                </button>
                            </motion.div>
                        ) : (
                            <motion.div
                                key="form"
                                initial={{ opacity: 0, y: 8 }}
                                animate={{ opacity: 1, y: 0 }}
                                exit={{ opacity: 0, y: -8 }}
                                transition={{ duration: 0.18 }}
                            >
                                <h1 className="mt-4 font-display text-2xl font-bold tracking-tight text-foreground">
                                    Choose your username
                                </h1>
                                <p className="mt-1.5 text-sm text-muted">
                                    People will find you by this handle on winkk.
                                </p>

                                <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-6 space-y-5">
                                    <div>
                                        <label
                                            htmlFor="username"
                                            className="mb-1.5 block text-sm font-medium text-foreground"
                                        >
                                            Username
                                        </label>

                                        <div className="relative">
                      <span
                          aria-hidden="true"
                          className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 select-none font-mono text-sm font-semibold text-muted"
                      >
                        @
                      </span>
                                            <input
                                                id="username"
                                                type="text"
                                                autoComplete="username"
                                                autoCapitalize="none"
                                                spellCheck={false}
                                                autoFocus
                                                placeholder="yourname"
                                                aria-invalid={Boolean(errors.username)}
                                                aria-describedby={errors.username ? 'username-error' : 'username-hint'}
                                                className="w-full rounded-xl border border-line bg-canvas py-2.5 pl-8 pr-4 text-sm text-foreground placeholder:text-muted/60 focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/25 aria-[invalid=true]:border-danger aria-[invalid=true]:focus:ring-danger/25"
                                                {...usernameField}
                                                onChange={(e) => {
                                                    e.target.value = e.target.value.replace(/^@+/, '').replace(/\s+/g, '');
                                                    usernameField.onChange(e);
                                                }}
                                            />
                                        </div>

                                        {errors.username ? (
                                            <p id="username-error" role="alert" className="mt-1.5 text-xs text-danger">
                                                {errors.username.message}
                                            </p>
                                        ) : (
                                            <p id="username-hint" className="mt-1.5 text-xs text-muted">
                                                3–24 characters. Letters, numbers, dots, and underscores.
                                            </p>
                                        )}
                                    </div>

                                    <button
                                        type="submit"
                                        disabled={checkMutation.isPending}
                                        className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover disabled:opacity-60"
                                    >
                                        {checkMutation.isPending ? (
                                            <>
                                                <Loader2 size={16} className="animate-spin" aria-hidden="true" />
                                                Checking availability...
                                            </>
                                        ) : (
                                            <>
                                                Check availability
                                                <ArrowRight size={16} aria-hidden="true" />
                                            </>
                                        )}
                                    </button>
                                </form>
                            </motion.div>
                        )}
                    </AnimatePresence>

                    <p className="mt-6 text-center text-xs text-muted">
                        Already have an account?{' '}
                        <Link to="/login" className="font-medium text-accent-soft hover:underline">
                            Log in
                        </Link>
                    </p>
                </motion.div>
            </main>
        </div>
    );
}