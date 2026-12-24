import { motion } from 'motion/react';
import { ArrowRight, Lock, Mail, MessageSquareWarning } from 'lucide-react';
import { CONTACT, FEATURES, SECURITY } from '../homeContent';
import EncryptedPreview from './EncryptedPreview';

interface HeroProps {
    onSignup: () => void;
    onLogin: () => void;
}

const reveal = {
    initial: { opacity: 0, y: 16 },
    whileInView: { opacity: 1, y: 0 },
    viewport: { once: true, amount: 0.2 },
    transition: { duration: 0.4 },
} as const;

export function Hero({ onSignup, onLogin }: HeroProps) {
    return (
        <section className="relative overflow-x-clip border-b border-line">
            <div className="mx-auto grid max-w-6xl grid-cols-1 items-center gap-12 px-6 py-16 md:grid-cols-12 md:py-24">
                <motion.div
                    initial={{ opacity: 0, y: 14 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ duration: 0.4 }}
                    className="flex flex-col items-start md:col-span-7"
                >
          <span className="inline-flex items-center gap-1.5 rounded-full bg-badge px-3 py-1 text-xs font-semibold tracking-wide text-badge-fg uppercase">
            <Lock size={12} aria-hidden="true" />
            End-to-end encrypted
          </span>

                    <h1 className="mt-6 font-display text-4xl font-bold leading-[1.05] tracking-tight text-foreground sm:text-6xl">
                        Every message finds its way
                    </h1>

                    <p className="mt-5 max-w-lg text-base leading-relaxed text-muted">
                        winkk keeps conversations private, instant, and yours alone — across every device,
                        every time.
                    </p>

                    <div className="mt-8 flex flex-wrap items-center gap-3">
                        <button
                            type="button"
                            onClick={onSignup}
                            className="inline-flex items-center gap-2 rounded-xl bg-accent px-5 py-3 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                        >
                            Start chatting — it&apos;s free
                            <ArrowRight size={16} aria-hidden="true" />
                        </button>
                        <button
                            type="button"
                            onClick={onLogin}
                            className="rounded-xl border border-line bg-elevated px-5 py-3 text-sm font-medium text-foreground transition-colors hover:bg-sidebar"
                        >
                            Log in
                        </button>
                    </div>
                </motion.div>

                <div className="flex justify-center md:col-span-5 md:justify-end">
                    <EncryptedPreview />
                </div>
            </div>
        </section>
    );
}

export function VisionBand() {
    return (
        <section className="border-b border-line bg-sidebar/50 py-16 md:py-20">
            <motion.div {...reveal} className="mx-auto max-w-6xl px-6">
                <div className="grid grid-cols-1 gap-6 md:grid-cols-12 md:items-end">
                    <h2 className="font-display text-3xl font-semibold leading-tight tracking-tight text-foreground md:col-span-5 md:text-4xl">
                        Our vision for conversation
                    </h2>
                    <p className="text-base leading-relaxed text-muted md:col-span-7">
                        We think messaging should feel like talking, not filing paperwork. No ads reading your
                        chats, no data brokers, no dark patterns built to keep you scrolling — just a fast,
                        private line to the people who matter, encrypted from the very first message.
                    </p>
                </div>
            </motion.div>
        </section>
    );
}

export function FeaturesSection() {
    return (
        <section id="features" className="scroll-mt-16 border-b border-line py-16 md:py-24">
            <motion.div {...reveal} className="mx-auto max-w-6xl px-6">
                <div className="max-w-2xl">
                    <h2 className="font-display text-3xl font-semibold tracking-tight text-foreground md:text-4xl">
                        What is winkk?
                    </h2>
                    <p className="mt-4 text-base leading-relaxed text-muted">
                        winkk is a messaging app built end-to-end encrypted by default. Every text, call, and
                        file transfer is locked before it leaves your device — only the people in the
                        conversation hold the keys to read it. No exceptions, no backdoors.
                    </p>
                </div>

                <div className="mt-10 grid grid-cols-1 gap-5 md:grid-cols-3">
                    {FEATURES.map(({ icon: Icon, title, body }) => (
                        <div
                            key={title}
                            className="rounded-2xl border border-line bg-elevated p-6 transition-colors hover:border-accent-soft"
                        >
              <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-sidebar text-accent-soft">
                <Icon size={20} aria-hidden="true" />
              </span>
                            <h3 className="mt-4 font-display text-xl font-semibold text-foreground">{title}</h3>
                            <p className="mt-2 text-sm leading-relaxed text-muted">{body}</p>
                        </div>
                    ))}
                </div>
            </motion.div>
        </section>
    );
}

export function SecuritySection() {
    return (
        <section
            id="security"
            className="scroll-mt-16 border-b border-line bg-sidebar/40 py-16 md:py-24"
        >
            <motion.div {...reveal} className="mx-auto max-w-6xl px-6">
                <div className="max-w-2xl">
                    <h2 className="font-display text-3xl font-semibold tracking-tight text-foreground md:text-4xl">
                        Security
                    </h2>
                    <p className="mt-4 text-base leading-relaxed text-muted">
                        Privacy isn&apos;t a setting you turn on — it&apos;s how winkk is built, from the moment
                        a message leaves your device to the moment it lands.
                    </p>
                </div>

                <div className="mt-10 grid grid-cols-1 gap-x-8 gap-y-8 sm:grid-cols-2 lg:grid-cols-4">
                    {SECURITY.map(({ icon: Icon, title, body }) => (
                        <div key={title} className="border-t border-line pt-5">
                            <Icon size={18} className="text-accent-soft" aria-hidden="true" />
                            <h3 className="mt-3 font-display text-base font-semibold text-foreground">{title}</h3>
                            <p className="mt-1.5 text-sm leading-relaxed text-muted">{body}</p>
                        </div>
                    ))}
                </div>
            </motion.div>
        </section>
    );
}

export function AboutSection() {
    return (
        <section id="about-us" className="scroll-mt-16 py-16 md:py-24">
            <motion.div {...reveal} className="mx-auto max-w-6xl px-6">
                <div className="max-w-2xl">
                    <h2 className="font-display text-3xl font-semibold tracking-tight text-foreground md:text-4xl">
                        About us
                    </h2>
                    <p className="mt-4 text-base leading-relaxed text-muted">
                        We&apos;re a small team building private, honest messaging. Here&apos;s how to reach us.
                    </p>
                </div>

                <div
                    id="contact-us"
                    className="mt-10 flex scroll-mt-20 flex-col gap-6 rounded-2xl border border-line bg-sidebar/60 p-6 sm:flex-row sm:items-center sm:justify-between md:p-8"
                >
                    <div>
                        <h3 className="font-display text-xl font-semibold text-foreground">
                            Contact us / Report
                        </h3>
                        <p className="mt-1.5 text-sm text-muted">
                            Questions, feedback, or something that needs flagging — pick whichever fits.
                        </p>
                    </div>

                    <div className="flex flex-wrap gap-3">
                        <a
                            href={CONTACT.email}
                            className="inline-flex items-center gap-2 rounded-xl bg-accent px-4 py-2.5 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                        >
                            <Mail size={15} aria-hidden="true" />
                            Email us
                        </a>
                        <a
                            href={CONTACT.reportUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="inline-flex items-center gap-2 rounded-xl border border-line bg-elevated px-4 py-2.5 text-sm font-medium text-foreground transition-colors hover:bg-sidebar"
                        >
                            <MessageSquareWarning size={15} aria-hidden="true" />
                            Report an issue
                        </a>
                    </div>
                </div>
            </motion.div>
        </section>
    );
}